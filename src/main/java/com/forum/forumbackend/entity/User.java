package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体，映射表 forum_user。
 */
@Data
@TableName("forum_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String studentId;

    private String nickname;

    /** 绑定邮箱（验证码注册/找回用，旧账号可能为空） */
    private String email;

    /** 加密密码，禁止返回前端 */
    @JsonIgnore
    private String passwordHash;

    /** USER / ADMIN */
    private String role;

    private String avatarUrl;

    /** 关注数（展示缓存） */
    private Integer followingCount;

    /** 粉丝数（展示缓存） */
    private Integer followerCount;

    private LocalDateTime createdAt;
}
