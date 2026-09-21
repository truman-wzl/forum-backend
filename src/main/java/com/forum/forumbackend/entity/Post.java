package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帖子实体，映射表 forum_post。带若干非数据库字段用于列表展示。
 */
@Data
@TableName("forum_post")
public class Post {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String content;

    /** 帖子图片 URL（可选） */
    private String imageUrl;

    /** 帖子视频 URL（可选） */
    private String videoUrl;

    private Long categoryId;

    /** 所属吧ID（吧帖必填，广场帖为 null） */
    private Long groupId;

    /** 所属吧内板块ID（吧帖必填） */
    private Long boardId;

    private Long authorId;

    private Integer likeCount;

    private Integer commentCount;

    /** NORMAL / DELETED */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ===== 以下为非数据库字段，仅用于返回前端 =====

    @TableField(exist = false)
    private String categoryName;

    /** 吧帖所属吧名 */
    @TableField(exist = false)
    private String groupName;

    /** 吧帖所属板块名 */
    @TableField(exist = false)
    private String boardName;

    @TableField(exist = false)
    private String authorNickname;

    @TableField(exist = false)
    private String authorAvatar;

    @TableField(exist = false)
    private Boolean liked;

    /** 当前登录用户是否已关注该帖作者 */
    @TableField(exist = false)
    private Boolean authorFollowed;
}
