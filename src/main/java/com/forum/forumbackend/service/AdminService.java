package com.forum.forumbackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.forum.forumbackend.common.context.LoginUser;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.exception.BusinessException;
import com.forum.forumbackend.entity.Comment;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.CommentMapper;
import com.forum.forumbackend.mapper.PostMapper;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 管理员业务：帖子管理、评论管理、用户管理。所有方法进入前校验管理员身份。
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<String> ROLES = Set.of("USER", "ADMIN");

    private final PostMapper postMapper;
    private final CommentMapper commentMapper;
    private final UserMapper userMapper;
    private final PostService postService;

    // ============================== 帖子管理 ==============================

    /** 分页查询全部帖子（可按状态、标题关键词过滤，含已删除） */
    public IPage<Post> listPosts(long page, long size, String status, String keyword) {
        requireAdmin();
        return postMapper.selectPage(new Page<>(page, size), Wrappers.<Post>lambdaQuery()
                .eq(StringUtils.hasText(status), Post::getStatus, status)
                .like(StringUtils.hasText(keyword), Post::getTitle, keyword)
                .orderByDesc(Post::getCreatedAt));
    }

    /** 恢复已删除帖子 */
    @Transactional(rollbackFor = Exception.class)
    public void restorePost(Long postId) {
        requireAdmin();
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(404, "帖子不存在");
        }
        post.setStatus("NORMAL");
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
    }

    // ============================== 评论管理 ==============================

    /** 分页查询评论（可按帖子过滤，含已删除） */
    public IPage<Comment> listComments(long page, long size, Long postId, String status) {
        requireAdmin();
        return commentMapper.selectPage(new Page<>(page, size), Wrappers.<Comment>lambdaQuery()
                .eq(postId != null, Comment::getPostId, postId)
                .eq(StringUtils.hasText(status), Comment::getStatus, status)
                .orderByDesc(Comment::getCreatedAt));
    }

    // ============================== 用户管理 ==============================

    /** 分页查询用户（可按学号/昵称关键词过滤） */
    public IPage<User> listUsers(long page, long size, String keyword) {
        requireAdmin();
        return userMapper.selectPage(new Page<>(page, size), Wrappers.<User>lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w
                        .like(User::getStudentId, keyword).or().like(User::getNickname, keyword))
                .orderByDesc(User::getCreatedAt));
    }

    /** 修改用户角色（USER / ADMIN） */
    @Transactional(rollbackFor = Exception.class)
    public void changeRole(Long userId, String role) {
        LoginUser admin = requireAdmin();
        if (!ROLES.contains(role)) {
            throw new BusinessException(400, "角色只能是 USER 或 ADMIN");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        // 不允许把自己降级，避免误操作导致无管理员
        if (admin.getUserId().equals(userId) && !"ADMIN".equalsIgnoreCase(role)) {
            throw new BusinessException(400, "不能修改自己的管理员角色");
        }
        user.setRole(role);
        userMapper.updateById(user);
    }

    /** 删除用户（不允许删除自己） */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long userId) {
        LoginUser admin = requireAdmin();
        if (admin.getUserId().equals(userId)) {
            throw new BusinessException(400, "不能删除当前登录的管理员账号");
        }
        if (userMapper.selectById(userId) == null) {
            throw new BusinessException(404, "用户不存在");
        }
        userMapper.deleteById(userId);
    }

    // ============================== 通用 ==============================

    /** 删除任意帖子（复用 PostService，管理员可越权删除） */
    public void deletePost(Long postId) {
        requireAdmin();
        postService.deletePost(postId);
    }

    /** 删除任意评论（复用 PostService，管理员可越权删除） */
    public void deleteComment(Long commentId) {
        requireAdmin();
        postService.deleteComment(commentId);
    }

    private LoginUser requireAdmin() {
        LoginUser current = UserContext.require();
        if (!current.isAdmin()) {
            throw new BusinessException(403, "需要管理员权限");
        }
        return current;
    }
}
