package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class GroupCreateRequest {
    @NotBlank(message = "吧名不能为空")
    @Size(max = 50, message = "吧名长度不能超过50")
    private String name;
    @Size(max = 200, message = "吧简介长度不能超过200")
    private String description;
    @Size(max = 5, message = "初始板块最多5个")
    private List<@NotBlank(message = "板块名不能为空白") @Size(max = 50, message = "板块名长度不能超过50") String> boardNames;
}
