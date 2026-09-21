package com.forum.forumbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 吧主任命/撤销小吧主请求。role 仅支持 MOD / MEMBER。
 */
@Data
public class MemberRoleRequest {

    @NotBlank(message = "角色不能为空")
    private String role;
}
