package com.forum.forumbackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserProfileVO {
    private Long id;

    private String studentId;

    private String nickname;

    private String avatarUrl;

    private String role;
    private LocalDateTime createdAt;

    private Integer followingCount;

    private Integer followerCount;

    private Integer postCount;
    private Boolean self;
    private Boolean followedByMe;
}
