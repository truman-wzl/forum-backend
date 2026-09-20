package com.forum.forumbackend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送邮箱验证码请求体（注册/找回/绑定通用）。
 * 找回场景需同时传 account（学号/昵称）以定位账号。
 */
@Data
public class SendCodeRequest {

    /** 找回密码时的目标账号（学号或昵称），其他场景可空 */
    @Size(max = 50, message = "账号长度不能超过50")
    private String account;

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
}
