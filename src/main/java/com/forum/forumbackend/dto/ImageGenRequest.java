package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ImageGenRequest {
    @NotBlank(message = "请输入图片描述")
    private String prompt;
}
