package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 智能摘要请求体：传入帖子正文，返回一句话摘要。
 */
@Data
public class SummaryRequest {

    @NotBlank(message = "待摘要内容不能为空")
    private String content;
}
