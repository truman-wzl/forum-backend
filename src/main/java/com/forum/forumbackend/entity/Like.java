package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 点赞实体，映射表 forum_like。UNIQUE(user_id, post_id) 保证一人一赞。
 */
@Data
@TableName("forum_like")
public class Like {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 点赞用户ID */
    private Long userId;

    /** 被点赞帖子ID */
    private Long postId;

    /** 点赞时间 */
    private LocalDateTime createdAt;
}
