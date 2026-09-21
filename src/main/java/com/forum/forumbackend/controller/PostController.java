package com.forum.forumbackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.dto.CommentCreateRequest;
import com.forum.forumbackend.dto.PostCreateRequest;
import com.forum.forumbackend.entity.Category;
import com.forum.forumbackend.entity.Comment;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 帖子接口（含评论、点赞、分类）。
 */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    /** 发布帖子 */
    @PostMapping
    public ApiResult<Post> createPost(@Valid @RequestBody PostCreateRequest request) {
        return ApiResult.ok("发布成功", postService.createPost(request));
    }

    /** 分页帖子列表，支持分类/吧/板块筛选、标题搜索、按作者过滤（用户主页用） */
    @GetMapping
    public ApiResult<IPage<Post>> listPosts(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) Long boardId) {
        return ApiResult.ok(postService.listPosts(page, size, categoryId, keyword, authorId, groupId, boardId));
    }

    /** 全部分类（字面量路径优先于 /{id}） */
    @GetMapping("/categories")
    public ApiResult<List<Category>> listCategories() {
        return ApiResult.ok(postService.listCategories());
    }

    /** 我发布的帖子（分页） */
    @GetMapping("/mine")
    public ApiResult<IPage<Post>> listMyPosts(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResult.ok(postService.listMyPosts(page, size));
    }

    /** 上传帖子图片/视频，返回可访问的 URL（type：image / video） */
    @PostMapping("/upload")
    public ApiResult<Map<String, String>> uploadMedia(@RequestParam("file") MultipartFile file,
                                                      @RequestParam(defaultValue = "image") String type) {
        return ApiResult.ok(Map.of("url", postService.uploadMedia(file, type)));
    }

    /** 帖子详情 */
    @GetMapping("/{id}")
    public ApiResult<Post> getPost(@PathVariable Long id) {
        return ApiResult.ok(postService.getPostDetail(id));
    }

    /** 删除帖子（作者、管理员，吧帖还支持吧主/小吧主） */
    @DeleteMapping("/{id}")
    public ApiResult<Void> deletePost(@PathVariable Long id) {
        postService.deletePost(id);
        return ApiResult.ok("删除成功", null);
    }

    /** 发表评论 */
    @PostMapping("/{id}/comments")
    public ApiResult<Comment> createComment(@PathVariable Long id,
                                            @Valid @RequestBody CommentCreateRequest request) {
        return ApiResult.ok("评论成功", postService.createComment(id, request));
    }

    /** 评论列表（嵌套结构） */
    @GetMapping("/{id}/comments")
    public ApiResult<List<Comment>> listComments(@PathVariable Long id) {
        return ApiResult.ok(postService.listComments(id));
    }

    /** 删除评论（作者或管理员） */
    @DeleteMapping("/comments/{commentId}")
    public ApiResult<Void> deleteComment(@PathVariable Long commentId) {
        postService.deleteComment(commentId);
        return ApiResult.ok("删除成功", null);
    }

    /** 点赞/取消点赞，返回操作后状态 */
    @PostMapping("/{id}/like")
    public ApiResult<Map<String, Boolean>> toggleLike(@PathVariable Long id) {
        return ApiResult.ok(Map.of("liked", postService.toggleLike(id)));
    }
}
