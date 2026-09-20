package com.forum.forumbackend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 找回密码：验证码重置新密码请求体。
 */
@Data
public class ResetPasswordRequest {

    @NotBlank(message = "请输入要找回的账号")
    @Size(max = 50, message = "账号长度不能超过50")
    private String account;

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "验证码不能为空")
    @Size(min = 6, max = 6, message = "验证码为6位数字")
    private String code;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需在6-32位之间")
    private String newPassword;
}
