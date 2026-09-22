package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@TableName("forum_comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String content;

    private Long authorId;

    private Long postId;

    private Long parentId;
    private String status;
    private LocalDateTime createdAt;


    @TableField(exist = false)
    private String authorNickname;
    @TableField(exist = false)
    private String authorAvatar;
    @TableField(exist = false)
    private List<Comment> children = new ArrayList<>();
}
