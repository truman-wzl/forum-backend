package com.forum.forumbackend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class GroupUpdateRequest {
    @Size(max = 50, message = "吧名长度不能超过50")
    private String name;
    @Size(max = 200, message = "吧简介长度不能超过200")
    private String description;
    @Size(max = 255, message = "头像地址过长")
    private String avatarUrl;
}
