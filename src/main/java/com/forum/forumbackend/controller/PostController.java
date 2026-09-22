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

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {
    private final PostService postService;

    @PostMapping
    public ApiResult<Post> createPost(@Valid @RequestBody PostCreateRequest request) {
        return ApiResult.ok("发布成功", postService.createPost(request));
    }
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
    @GetMapping("/categories")
    public ApiResult<List<Category>> listCategories() {
        return ApiResult.ok(postService.listCategories());
    }
    @GetMapping("/mine")
    public ApiResult<IPage<Post>> listMyPosts(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResult.ok(postService.listMyPosts(page, size));
    }
    @PostMapping("/upload")
    public ApiResult<Map<String, String>> uploadMedia(@RequestParam("file") MultipartFile file,
                                                      @RequestParam(defaultValue = "image") String type) {
        return ApiResult.ok(Map.of("url", postService.uploadMedia(file, type)));
    }
    @GetMapping("/{id}")
    public ApiResult<Post> getPost(@PathVariable Long id) {
        return ApiResult.ok(postService.getPostDetail(id));
    }
    @DeleteMapping("/{id}")
    public ApiResult<Void> deletePost(@PathVariable Long id) {
        postService.deletePost(id);
        return ApiResult.ok("删除成功", null);
    }
    @PostMapping("/{id}/comments")
    public ApiResult<Comment> createComment(@PathVariable Long id,
                                            @Valid @RequestBody CommentCreateRequest request) {
        return ApiResult.ok("评论成功", postService.createComment(id, request));
    }
    @GetMapping("/{id}/comments")
    public ApiResult<List<Comment>> listComments(@PathVariable Long id) {
        return ApiResult.ok(postService.listComments(id));
    }
    @DeleteMapping("/comments/{commentId}")
    public ApiResult<Void> deleteComment(@PathVariable Long commentId) {
        postService.deleteComment(commentId);
        return ApiResult.ok("删除成功", null);
    }
    @PostMapping("/{id}/like")
    public ApiResult<Map<String, Boolean>> toggleLike(@PathVariable Long id) {
        return ApiResult.ok(Map.of("liked", postService.toggleLike(id)));
    }
}
