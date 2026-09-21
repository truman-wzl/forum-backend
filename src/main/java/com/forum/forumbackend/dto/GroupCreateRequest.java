package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 创建吧请求。创建者自动成为吧主；不传板块时自动生成默认「闲聊」板块。
 */
@Data
public class GroupCreateRequest {

    @NotBlank(message = "吧名不能为空")
    @Size(max = 50, message = "吧名长度不能超过50")
    private String name;

    @Size(max = 200, message = "吧简介长度不能超过200")
    private String description;

    /** 初始板块名（可选 1~5 个，缺省自动建「闲聊」） */
    @Size(max = 5, message = "初始板块最多5个")
    private List<@NotBlank(message = "板块名不能为空白") @Size(max = 50, message = "板块名长度不能超过50") String> boardNames;
}
