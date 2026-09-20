package com.forum.forumbackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.entity.Comment;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员接口（需 Token 且角色为 ADMIN）。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // ===== 帖子管理 =====

    /** 全部帖子（含已删除），可按状态/标题过滤 */
    @GetMapping("/posts")
    public ApiResult<IPage<Post>> listPosts(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(adminService.listPosts(page, size, status, keyword));
    }

    /** 删除任意帖子 */
    @DeleteMapping("/posts/{id}")
    public ApiResult<Void> deletePost(@PathVariable Long id) {
        adminService.deletePost(id);
        return ApiResult.ok("删除成功", null);
    }

    /** 恢复已删除帖子 */
    @PutMapping("/posts/{id}/restore")
    public ApiResult<Void> restorePost(@PathVariable Long id) {
        adminService.restorePost(id);
        return ApiResult.ok("恢复成功", null);
    }

    // ===== 评论管理 =====

    /** 全部评论（含已删除），可按帖子/状态过滤 */
    @GetMapping("/comments")
    public ApiResult<IPage<Comment>> listComments(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long postId,
            @RequestParam(required = false) String status) {
        return ApiResult.ok(adminService.listComments(page, size, postId, status));
    }

    /** 删除任意评论 */
    @DeleteMapping("/comments/{id}")
    public ApiResult<Void> deleteComment(@PathVariable Long id) {
        adminService.deleteComment(id);
        return ApiResult.ok("删除成功", null);
    }

    // ===== 用户管理 =====

    /** 用户列表，可按学号/昵称搜索 */
    @GetMapping("/users")
    public ApiResult<IPage<User>> listUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(adminService.listUsers(page, size, keyword));
    }

    /** 修改用户角色：USER / ADMIN */
    @PutMapping("/users/{id}/role")
    public ApiResult<Void> changeRole(@PathVariable Long id, @RequestParam String role) {
        adminService.changeRole(id, role);
        return ApiResult.ok("修改成功", null);
    }

    /** 删除用户 */
    @DeleteMapping("/users/{id}")
    public ApiResult<Void> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ApiResult.ok("删除成功", null);
    }
}
