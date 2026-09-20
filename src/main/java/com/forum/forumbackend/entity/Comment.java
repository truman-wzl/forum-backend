package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 评论实体，映射表 forum_comment。支持一级嵌套回复。
 */
@Data
@TableName("forum_comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String content;

    private Long authorId;

    private Long postId;

    /** 父评论ID，为空表示顶级评论 */
    private Long parentId;

    /** NORMAL / DELETED */
    private String status;

    private LocalDateTime createdAt;

    // ===== 以下为非数据库字段，仅用于返回前端 =====

    @TableField(exist = false)
    private String authorNickname;

    @TableField(exist = false)
    private String authorAvatar;

    @TableField(exist = false)
    private List<Comment> children = new ArrayList<>();
}
