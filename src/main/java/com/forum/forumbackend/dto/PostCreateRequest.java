package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发帖请求体。
 */
@Data
public class PostCreateRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200")
    private String title;

    @NotBlank(message = "正文不能为空")
    private String content;

    /** 图片 URL（可选，由 /api/posts/upload 返回） */
    @Size(max = 255, message = "图片地址过长")
    private String imageUrl;

    /** 视频 URL（可选，由 /api/posts/upload 返回） */
    @Size(max = 255, message = "视频地址过长")
    private String videoUrl;

    @NotNull(message = "请选择分类")
    private Long categoryId;
}
