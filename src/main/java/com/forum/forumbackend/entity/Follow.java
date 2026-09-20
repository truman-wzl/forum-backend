package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 关注关系实体，映射表 forum_follow。一条有向边：followerId 关注了 followeeId。
 * UNIQUE(follower_id, followee_id) 保证不会重复关注。
 */
@Data
@TableName("forum_follow")
public class Follow {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 发起关注的用户ID */
    private Long followerId;

    /** 被关注的用户ID */
    private Long followeeId;

    private LocalDateTime createdAt;
}
