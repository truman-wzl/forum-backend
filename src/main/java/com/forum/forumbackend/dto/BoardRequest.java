package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BoardRequest {
    @NotBlank(message = "板块名不能为空")
    @Size(max = 50, message = "板块名长度不能超过50")
    private String name;
}
