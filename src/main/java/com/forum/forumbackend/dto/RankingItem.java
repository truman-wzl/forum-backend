package com.forum.forumbackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RankingItem {
    private Long postId;

    private String title;

    private Long authorId;

    private String authorNickname;

    private String authorAvatar;

    private Integer score;
    private Integer likeScore;
    private Integer commentScore;
    private Integer heat;
    private LocalDateTime createdAt;

    private Boolean mine;
}
