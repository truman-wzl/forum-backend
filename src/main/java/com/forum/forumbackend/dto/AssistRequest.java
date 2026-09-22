package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssistRequest {
    @NotBlank(message = "关键词不能为空")
    private String keywords;
    private String categoryName;
}
