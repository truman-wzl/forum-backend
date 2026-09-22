package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PostCreateRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200")
    private String title;
    @NotBlank(message = "正文不能为空")
    private String content;
    @Size(max = 255, message = "图片地址过长")
    private String imageUrl;
    @Size(max = 255, message = "视频地址过长")
    private String videoUrl;
    private Long categoryId;
    private Long groupId;
    private Long boardId;
}
