package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI 生图请求：一段画面描述。
 */
@Data
public class ImageGenRequest {

    /** 期望生成图片的画面描述（中英文均可） */
    @NotBlank(message = "请输入图片描述")
    private String prompt;
}
