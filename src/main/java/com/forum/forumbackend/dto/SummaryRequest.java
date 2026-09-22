package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SummaryRequest {
    @NotBlank(message = "待摘要内容不能为空")
    private String content;
}
