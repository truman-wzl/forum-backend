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
