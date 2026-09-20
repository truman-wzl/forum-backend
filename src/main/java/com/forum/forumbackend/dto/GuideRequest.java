package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 客服导览请求体：回答简单的 FAQ 问题。
 */
@Data
public class GuideRequest {

    @NotBlank(message = "问题不能为空")
    private String question;
}
