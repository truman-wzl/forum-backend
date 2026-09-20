package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发表评论请求体。parentId 为空表示顶级评论，非空表示回复某条评论。
 */
@Data
public class CommentCreateRequest {

    @NotBlank(message = "评论内容不能为空")
    @Size(max = 1000, message = "评论内容长度不能超过1000")
    private String content;

    /** 父评论ID（可选，支持一级嵌套回复） */
    private Long parentId;
}
