package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("forum_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentId;

    private String nickname;

    private String email;
    @JsonIgnore
    private String passwordHash;
    private String role;
    private String avatarUrl;

    private Integer followingCount;
    private Integer followerCount;
    private LocalDateTime createdAt;
}
