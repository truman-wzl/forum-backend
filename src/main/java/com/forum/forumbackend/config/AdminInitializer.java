package com.forum.forumbackend.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 启动初始化：确保系统存在一个默认管理员账号，解决管理员接口无法首次访问的问题。
 * 已存在管理员则跳过。生产环境请尽快登录并修改密码。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private static final String ADMIN_STUDENT_ID = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        boolean hasAdmin = userMapper.exists(
                Wrappers.<User>lambdaQuery().eq(User::getRole, "ADMIN"));
        if (hasAdmin) {
            return;
        }
        User admin = new User();
        admin.setStudentId(ADMIN_STUDENT_ID);
        admin.setNickname("管理员");
        admin.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
        admin.setRole("ADMIN");
        admin.setCreatedAt(LocalDateTime.now());
        userMapper.insert(admin);
        log.warn("已创建默认管理员账号：studentId={}，password={}，请登录后尽快修改密码！",
                ADMIN_STUDENT_ID, ADMIN_PASSWORD);
    }
}
