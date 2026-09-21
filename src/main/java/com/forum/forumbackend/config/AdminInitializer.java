package com.forum.forumbackend.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 启动初始化：当库中不存在任何管理员时，按配置创建初始管理员，解决管理员接口无法首次访问的问题。
 * 账号密码来自 forum.admin.*（推荐用环境变量 FORUM_ADMIN_INIT_PASSWORD 注入），
 * 未配置密码则跳过创建，避免生成默认弱口令；已存在管理员则跳过。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${forum.admin.student-id:admin}")
    private String adminStudentId;

    @Value("${forum.admin.init-password:}")
    private String adminInitPassword;

    @Override
    public void run(String... args) {
        boolean hasAdmin = userMapper.exists(
                Wrappers.<User>lambdaQuery().eq(User::getRole, "ADMIN"));
        if (hasAdmin) {
            return;
        }
        if (!StringUtils.hasText(adminInitPassword)) {
            log.warn("库中暂无管理员账号，且未配置 forum.admin.init-password"
                    + "（可设置环境变量 FORUM_ADMIN_INIT_PASSWORD），已跳过初始管理员创建。");
            return;
        }
        User admin = new User();
        admin.setStudentId(adminStudentId);
        admin.setNickname("管理员");
        admin.setPasswordHash(passwordEncoder.encode(adminInitPassword));
        admin.setRole("ADMIN");
        admin.setCreatedAt(LocalDateTime.now());
        userMapper.insert(admin);
        log.warn("已创建初始管理员账号：studentId={}，请登录后尽快修改密码！", adminStudentId);
    }
}
