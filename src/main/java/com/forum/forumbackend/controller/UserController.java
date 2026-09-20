package com.forum.forumbackend.controller;

import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.dto.BindEmailRequest;
import com.forum.forumbackend.dto.ChangePasswordRequest;
import com.forum.forumbackend.dto.LoginRequest;
import com.forum.forumbackend.dto.NicknameRequest;
import com.forum.forumbackend.dto.RegisterRequest;
import com.forum.forumbackend.dto.ResetPasswordRequest;
import com.forum.forumbackend.dto.SendCodeRequest;
import com.forum.forumbackend.dto.UserBriefVO;
import com.forum.forumbackend.dto.UserProfileVO;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.service.FollowService;
import com.forum.forumbackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 用户接口。
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final FollowService followService;

    /** 注册（无需 Token，需邮箱验证码） */
    @PostMapping("/register")
    public ApiResult<User> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResult.ok("注册成功", userService.register(request));
    }

    /** 注册前发邮箱验证码（无需 Token） */
    @PostMapping("/register/code")
    public ApiResult<Void> sendRegisterCode(@Valid @RequestBody SendCodeRequest request) {
        userService.sendRegisterCode(request.getEmail());
        return ApiResult.ok("验证码已发送，请查收邮箱（5分钟内有效）", null);
    }

    /** 找回密码发码（无需 Token，需账号与绑定邮箱匹配） */
    @PostMapping("/forgot/code")
    public ApiResult<Void> sendForgotCode(@Valid @RequestBody SendCodeRequest request) {
        userService.sendForgotCode(request.getAccount(), request.getEmail());
        return ApiResult.ok("验证码已发送，请查收邮箱（5分钟内有效）", null);
    }

    /** 验证码重置密码（无需 Token） */
    @PostMapping("/forgot/reset")
    public ApiResult<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(request);
        return ApiResult.ok("密码重置成功，请用新密码登录", null);
    }

    /** 个人中心换绑邮箱发码（需 Token，码发往新邮箱） */
    @PostMapping("/email/code")
    public ApiResult<Void> sendBindCode(@Valid @RequestBody SendCodeRequest request) {
        userService.sendBindCode(request.getEmail());
        return ApiResult.ok("验证码已发送到新邮箱，请查收", null);
    }

    /** 个人中心绑定/换绑邮箱（需 Token + 验证码） */
    @PutMapping("/email")
    public ApiResult<User> updateEmail(@Valid @RequestBody BindEmailRequest request) {
        return ApiResult.ok("邮箱绑定成功", userService.updateEmail(request));
    }

    /** 登录（无需 Token），返回 token + user */
    @PostMapping("/login")
    public ApiResult<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        return ApiResult.ok("登录成功", userService.login(request));
    }

    /** 用户详情（需 Token） */
    @GetMapping("/{id}")
    public ApiResult<User> getUser(@PathVariable Long id) {
        return ApiResult.ok(userService.getUserById(id));
    }

    /** 上传/更新当前登录用户的头像（需 Token） */
    @PostMapping("/avatar")
    public ApiResult<User> updateAvatar(@RequestParam("file") MultipartFile file) {
        return ApiResult.ok("头像更新成功", userService.updateAvatar(file));
    }

    /** 修改当前登录用户的昵称（需 Token） */
    @PutMapping("/nickname")
    public ApiResult<User> updateNickname(@Valid @RequestBody NicknameRequest request) {
        return ApiResult.ok("昵称修改成功", userService.updateNickname(request));
    }

    /** 修改当前登录用户的密码（需 Token，验证旧密码） */
    @PutMapping("/password")
    public ApiResult<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return ApiResult.ok("密码修改成功", null);
    }

    // ==================== 关注 / 粉丝 ====================

    /** 用户公开主页资料（需 Token，用于判断是否已关注） */
    @GetMapping("/{id}/profile")
    public ApiResult<UserProfileVO> getUserProfile(@PathVariable Long id) {
        return ApiResult.ok(followService.getProfile(id));
    }

    /** 关注/取关切换（需 Token），返回操作后状态 */
    @PostMapping("/{id}/follow")
    public ApiResult<Map<String, Boolean>> toggleFollow(@PathVariable Long id) {
        return ApiResult.ok(Map.of("followed", followService.toggleFollow(id)));
    }

    /** 粉丝列表（关注了 TA 的人） */
    @GetMapping("/{id}/followers")
    public ApiResult<List<UserBriefVO>> listFollowers(@PathVariable Long id) {
        return ApiResult.ok(followService.listFollowers(id));
    }

    /** 关注列表（TA 关注的人） */
    @GetMapping("/{id}/following")
    public ApiResult<List<UserBriefVO>> listFollowing(@PathVariable Long id) {
        return ApiResult.ok(followService.listFollowing(id));
    }
}
