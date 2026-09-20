package com.forum.forumbackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户公开主页资料（任何人可见，不含隐私字段）。
 */
@Data
public class UserProfileVO {

    private Long id;

    private String studentId;

    private String nickname;

    private String avatarUrl;

    /** USER / ADMIN */
    private String role;

    private LocalDateTime createdAt;

    private Integer followingCount;

    private Integer followerCount;

    /** 该用户发帖数 */
    private Integer postCount;

    /** 是否是当前登录用户本人 */
    private Boolean self;

    /** 当前登录用户是否已关注 TA（本人无意义，前端按 self 处理） */
    private Boolean followedByMe;
}
