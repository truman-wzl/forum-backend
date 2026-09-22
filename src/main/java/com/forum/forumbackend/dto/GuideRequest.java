package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GuideRequest {
    @NotBlank(message = "问题不能为空")
    private String question;
}
