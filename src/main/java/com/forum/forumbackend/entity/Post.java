package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("forum_post")
public class Post {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;

    private String content;

    private String imageUrl;
    private String videoUrl;
    private Long categoryId;

    private Long groupId;
    private Long boardId;
    private Long authorId;

    private Integer likeCount;

    private Integer commentCount;

    private String status;
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;


    @TableField(exist = false)
    private String categoryName;
    @TableField(exist = false)
    private String groupName;
    @TableField(exist = false)
    private String boardName;
    @TableField(exist = false)
    private String authorNickname;
    @TableField(exist = false)
    private String authorAvatar;
    @TableField(exist = false)
    private Boolean liked;
    @TableField(exist = false)
    private Boolean authorFollowed;
}
