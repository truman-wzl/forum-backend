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

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final FollowService followService;
    @PostMapping("/register")
    public ApiResult<User> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResult.ok("注册成功", userService.register(request));
    }
    @PostMapping("/register/code")
    public ApiResult<Void> sendRegisterCode(@Valid @RequestBody SendCodeRequest request) {
        userService.sendRegisterCode(request.getEmail());
        return ApiResult.ok("验证码已发送，请查收邮箱（5分钟内有效）", null);
    }
    @PostMapping("/forgot/code")
    public ApiResult<Void> sendForgotCode(@Valid @RequestBody SendCodeRequest request) {
        userService.sendForgotCode(request.getAccount(), request.getEmail());
        return ApiResult.ok("验证码已发送，请查收邮箱（5分钟内有效）", null);
    }
    @PostMapping("/forgot/reset")
    public ApiResult<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(request);
        return ApiResult.ok("密码重置成功，请用新密码登录", null);
    }
    @PostMapping("/email/code")
    public ApiResult<Void> sendBindCode(@Valid @RequestBody SendCodeRequest request) {
        userService.sendBindCode(request.getEmail());
        return ApiResult.ok("验证码已发送到新邮箱，请查收", null);
    }
    @PutMapping("/email")
    public ApiResult<User> updateEmail(@Valid @RequestBody BindEmailRequest request) {
        return ApiResult.ok("邮箱绑定成功", userService.updateEmail(request));
    }
    @PostMapping("/login")
    public ApiResult<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        return ApiResult.ok("登录成功", userService.login(request));
    }
    @GetMapping("/{id}")
    public ApiResult<User> getUser(@PathVariable Long id) {
        return ApiResult.ok(userService.getUserById(id));
    }
    @PostMapping("/avatar")
    public ApiResult<User> updateAvatar(@RequestParam("file") MultipartFile file) {
        return ApiResult.ok("头像更新成功", userService.updateAvatar(file));
    }
    @PutMapping("/nickname")
    public ApiResult<User> updateNickname(@Valid @RequestBody NicknameRequest request) {
        return ApiResult.ok("昵称修改成功", userService.updateNickname(request));
    }
    @PutMapping("/password")
    public ApiResult<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return ApiResult.ok("密码修改成功", null);
    }

    @GetMapping("/{id}/profile")
    public ApiResult<UserProfileVO> getUserProfile(@PathVariable Long id) {
        return ApiResult.ok(followService.getProfile(id));
    }
    @PostMapping("/{id}/follow")
    public ApiResult<Map<String, Boolean>> toggleFollow(@PathVariable Long id) {
        return ApiResult.ok(Map.of("followed", followService.toggleFollow(id)));
    }
    @GetMapping("/{id}/followers")
    public ApiResult<List<UserBriefVO>> listFollowers(@PathVariable Long id) {
        return ApiResult.ok(followService.listFollowers(id));
    }
    @GetMapping("/{id}/following")
    public ApiResult<List<UserBriefVO>> listFollowing(@PathVariable Long id) {
        return ApiResult.ok(followService.listFollowing(id));
    }
}
