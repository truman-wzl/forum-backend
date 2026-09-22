package com.forum.forumbackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserBriefVO {
    private Long id;

    private String studentId;

    private String nickname;

    private String avatarUrl;

    private Integer followingCount;

    private Integer followerCount;

    private Boolean followedByMe;
    private LocalDateTime relatedAt;
}
