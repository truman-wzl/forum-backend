package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MemberRoleRequest {
    @NotBlank(message = "角色不能为空")
    private String role;
}
