package com.forum.forumbackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户简要信息，用于关注/粉丝列表项。
 */
@Data
public class UserBriefVO {

    private Long id;

    private String studentId;

    private String nickname;

    private String avatarUrl;

    private Integer followingCount;

    private Integer followerCount;

    /** 当前登录用户是否已关注该用户（列表里可直接取关/回关） */
    private Boolean followedByMe;

    /** 关系建立时间：粉丝列表=TA关注我的时间，关注列表=我关注TA的时间 */
    private LocalDateTime relatedAt;
}
