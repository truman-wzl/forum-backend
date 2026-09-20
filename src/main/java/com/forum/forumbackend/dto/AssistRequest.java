package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发帖助手请求体：根据关键词生成帖子草稿。
 */
@Data
public class AssistRequest {

    @NotBlank(message = "关键词不能为空")
    private String keywords;

    /** 可选：期望的分类名，用于让草稿更贴合板块 */
    private String categoryName;
}
