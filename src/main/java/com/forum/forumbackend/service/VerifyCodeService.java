package com.forum.forumbackend.service;

import com.forum.forumbackend.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 邮箱验证码服务：内存存储（重启即失效，课设场景足够）。
 * 规则：6 位数字、5 分钟有效、60 秒重发冷却、连错 5 次作废、验证通过立即销毁（一次性）。
 */
@Slf4j
@Service
public class VerifyCodeService {

    /** 使用场景：注册 / 绑定换绑邮箱 / 找回密码 */
    public static final String SCENE_REGISTER = "REGISTER";
    public static final String SCENE_BIND = "BIND";
    public static final String SCENE_RESET = "RESET";

    private static final long TTL_MILLIS = 5 * 60 * 1000L;
    private static final long RESEND_COOLDOWN_MILLIS = 60 * 1000L;
    private static final int MAX_FAIL = 5;

    private final JavaMailSender mailSender;
    private final SecureRandom random = new SecureRandom();

    @Value("${spring.mail.username:}")
    private String from;

    /** key = scene + ":" + email(小写) */
    private final Map<String, CodeEntry> store = new ConcurrentHashMap<>();

    public VerifyCodeService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    private static class CodeEntry {
        final String code;
        final long expireAt;
        final long sentAt;
        int failCount;

        CodeEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
            this.sentAt = System.currentTimeMillis();
        }
    }

    /** 生成并发送验证码邮件 */
    public void send(String email, String scene) {
        String normalized = normalize(email);
        String key = scene + ":" + normalized;
        cleanExpired();

        CodeEntry old = store.get(key);
        if (old != null && System.currentTimeMillis() - old.sentAt < RESEND_COOLDOWN_MILLIS) {
            long waitSec = (RESEND_COOLDOWN_MILLIS - (System.currentTimeMillis() - old.sentAt)) / 1000 + 1;
            throw new BusinessException(429, "发送太快了，请 " + waitSec + " 秒后重试");
        }

        String code = String.format("%06d", random.nextInt(1000000));
        store.put(key, new CodeEntry(code, System.currentTimeMillis() + TTL_MILLIS));

        String subject = switch (scene) {
            case SCENE_REGISTER -> "【简易智能贴吧】注册邮箱验证码";
            case SCENE_BIND -> "【简易智能贴吧】绑定邮箱验证码";
            default -> "【简易智能贴吧】找回密码验证码";
        };
        String body = "您的验证码是：" + code + "\n"
                + "有效期 5 分钟，请勿泄露给任何人。\n"
                + "如果这不是您本人的操作，请忽略本邮件。";
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(normalized);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("验证码邮件已发送至 {}", normalized);
        } catch (Exception e) {
            store.remove(key);
            log.error("邮件发送失败", e);
            throw new BusinessException(500, "邮件发送失败，请确认 SMTP 邮箱与授权码已配置（" + e.getClass().getSimpleName() + "）");
        }
    }

    /** 校验验证码，通过后立即销毁；错误则计数，连错 5 次作废 */
    public void verify(String email, String scene, String code) {
        String normalized = normalize(email);
        String key = scene + ":" + normalized;
        CodeEntry entry = store.get(key);
        if (entry == null) {
            throw new BusinessException(400, "请先获取验证码");
        }
        if (System.currentTimeMillis() > entry.expireAt) {
            store.remove(key);
            throw new BusinessException(400, "验证码已过期，请重新获取");
        }
        if (!entry.code.equals(code == null ? null : code.trim())) {
            entry.failCount++;
            if (entry.failCount >= MAX_FAIL) {
                store.remove(key);
                throw new BusinessException(400, "验证码错误次数过多，已作废，请重新获取");
            }
            throw new BusinessException(400, "验证码不正确，还可尝试 " + (MAX_FAIL - entry.failCount) + " 次");
        }
        store.remove(key);
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private void cleanExpired() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(e -> now > e.getValue().expireAt);
    }
}
