package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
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

    /** 分类ID（广场帖必填，吧帖不传；由 PostService 分支校验） */
    private Long categoryId;

    /** 吧ID（可选；传了即为吧帖，需同时传 boardId） */
    private Long groupId;

    /** 吧内板块ID（吧帖必填，且必须属于 groupId） */
    private Long boardId;
}
