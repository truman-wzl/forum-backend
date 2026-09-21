package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建/重命名吧内板块请求。
 */
@Data
public class BoardRequest {

    @NotBlank(message = "板块名不能为空")
    @Size(max = 50, message = "板块名长度不能超过50")
    private String name;
}
