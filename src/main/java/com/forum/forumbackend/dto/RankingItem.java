package com.forum.forumbackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 榜单条目：一条帖子在某个维度（热度/点赞/评论）下的排名数据。
 */
@Data
public class RankingItem {

    private Long postId;

    private String title;

    private Long authorId;

    private String authorNickname;

    private String authorAvatar;

    /** 当前维度下的得分（用于排序与展示） */
    private Integer score;

    /** 窗口内/累计点赞数 */
    private Integer likeScore;

    /** 窗口内/累计评论数 */
    private Integer commentScore;

    /** 热度 = 点赞 + 评论×2 */
    private Integer heat;

    private LocalDateTime createdAt;

    /** 是否当前登录用户自己的帖子（全站榜用于高亮） */
    private Boolean mine;
}
