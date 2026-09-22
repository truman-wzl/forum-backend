package com.forum.forumbackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.entity.Comment;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService adminService;


    @GetMapping("/posts")
    public ApiResult<IPage<Post>> listPosts(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(adminService.listPosts(page, size, status, keyword));
    }
    @DeleteMapping("/posts/{id}")
    public ApiResult<Void> deletePost(@PathVariable Long id) {
        adminService.deletePost(id);
        return ApiResult.ok("删除成功", null);
    }
    @PutMapping("/posts/{id}/restore")
    public ApiResult<Void> restorePost(@PathVariable Long id) {
        adminService.restorePost(id);
        return ApiResult.ok("恢复成功", null);
    }

    @GetMapping("/comments")
    public ApiResult<IPage<Comment>> listComments(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long postId,
            @RequestParam(required = false) String status) {
        return ApiResult.ok(adminService.listComments(page, size, postId, status));
    }
    @DeleteMapping("/comments/{id}")
    public ApiResult<Void> deleteComment(@PathVariable Long id) {
        adminService.deleteComment(id);
        return ApiResult.ok("删除成功", null);
    }

    @GetMapping("/users")
    public ApiResult<IPage<User>> listUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(adminService.listUsers(page, size, keyword));
    }
    @PutMapping("/users/{id}/role")
    public ApiResult<Void> changeRole(@PathVariable Long id, @RequestParam String role) {
        adminService.changeRole(id, role);
        return ApiResult.ok("修改成功", null);
    }
    @DeleteMapping("/users/{id}")
    public ApiResult<Void> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ApiResult.ok("删除成功", null);
    }
}
