package com.forum.forumbackend.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.forum.forumbackend.entity.Category;
import com.forum.forumbackend.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CategoryInitializer implements CommandLineRunner {
    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "闲聊灌水", "学习交流", "校园生活", "兴趣爱好", "资源分享", "求助问答");

    private final CategoryMapper categoryMapper;
    @Override
    public void run(String... args) {
        if (categoryMapper.exists(Wrappers.<Category>lambdaQuery())) {
            return;
        }
        for (int i = 0; i < DEFAULT_CATEGORIES.size(); i++) {
            Category category = new Category();
            category.setName(DEFAULT_CATEGORIES.get(i));
            category.setSortOrder(i + 1);
            category.setCreatedAt(LocalDateTime.now());
            categoryMapper.insert(category);
        }
        log.info("已初始化默认板块：{}", DEFAULT_CATEGORIES);
    }
}
