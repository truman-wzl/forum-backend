package com.forum.forumbackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.forum.forumbackend.common.context.LoginUser;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.exception.BusinessException;
import com.forum.forumbackend.dto.CommentCreateRequest;
import com.forum.forumbackend.dto.PostCreateRequest;
import com.forum.forumbackend.entity.Category;
import com.forum.forumbackend.entity.Comment;
import com.forum.forumbackend.entity.Group;
import com.forum.forumbackend.entity.GroupBoard;
import com.forum.forumbackend.entity.Like;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.CategoryMapper;
import com.forum.forumbackend.mapper.CommentMapper;
import com.forum.forumbackend.mapper.GroupBoardMapper;
import com.forum.forumbackend.mapper.GroupMapper;
import com.forum.forumbackend.mapper.LikeMapper;
import com.forum.forumbackend.mapper.PostMapper;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 帖子业务：发帖（广场帖/吧帖）、列表、详情、删除、评论（一级嵌套）、点赞（一人一赞）、分类。
 */
@Service
@RequiredArgsConstructor
public class PostService {

    private static final String NORMAL = "NORMAL";
    private static final String DELETED = "DELETED";

    private final PostMapper postMapper;
    private final CommentMapper commentMapper;
    private final LikeMapper likeMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final FollowService followService;
    private final GroupMapper groupMapper;
    private final GroupBoardMapper groupBoardMapper;
    private final GroupService groupService;

    @Value("${forum.upload.dir}")
    private String uploadDir;

    private static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");
    private static final Set<String> VIDEO_EXT = Set.of("mp4", "webm", "ogg", "mov", "m4v");

    // ============================== 帖子 ==============================

    @Transactional(rollbackFor = Exception.class)
    public Post createPost(PostCreateRequest req) {
        LoginUser current = UserContext.require();
        Post post = new Post();
        post.setTitle(req.getTitle());
        post.setContent(req.getContent());
        post.setImageUrl(StringUtils.hasText(req.getImageUrl()) ? req.getImageUrl().trim() : null);
        post.setVideoUrl(StringUtils.hasText(req.getVideoUrl()) ? req.getVideoUrl().trim() : null);
        if (req.getGroupId() != null) {
            // 吧帖：吧存在、板块归属正确、发帖人是吧成员；不占用全局分类
            if (req.getBoardId() == null) {
                throw new BusinessException(400, "请选择吧内板块");
            }
            groupService.getNormal(req.getGroupId());
            GroupBoard board = groupService.getBoardInGroup(req.getGroupId(), req.getBoardId());
            groupService.requireMember(req.getGroupId(), current.getUserId());
            post.setGroupId(req.getGroupId());
            post.setBoardId(board.getId());
        } else {
            // 广场帖：维持原有全局分类校验
            if (req.getCategoryId() == null) {
                throw new BusinessException(400, "请选择分类");
            }
            if (categoryMapper.selectById(req.getCategoryId()) == null) {
                throw new BusinessException(400, "所选分类不存在");
            }
            post.setCategoryId(req.getCategoryId());
        }
        post.setAuthorId(current.getUserId());
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setStatus(NORMAL);
        post.setCreatedAt(LocalDateTime.now());
        postMapper.insert(post);
        return fillPosts(Collections.singletonList(post), current.getUserId()).get(0);
    }

    public IPage<Post> listPosts(long current, long size, Long categoryId, String keyword) {
        return listPosts(current, size, categoryId, keyword, null);
    }

    public IPage<Post> listPosts(long current, long size, Long categoryId, String keyword, Long authorId) {
        return listPosts(current, size, categoryId, keyword, authorId, null, null);
    }

    /** 分页帖子列表，支持分类/吧/板块过滤、标题搜索、按作者过滤 */
    public IPage<Post> listPosts(long current, long size, Long categoryId, String keyword,
                                 Long authorId, Long groupId, Long boardId) {
        Long userId = UserContext.userId();
        Page<Post> page = new Page<>(current, size);
        IPage<Post> result = postMapper.selectPage(page, Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, NORMAL)
                .eq(categoryId != null, Post::getCategoryId, categoryId)
                .eq(authorId != null, Post::getAuthorId, authorId)
                .eq(groupId != null, Post::getGroupId, groupId)
                .eq(boardId != null, Post::getBoardId, boardId)
                .like(StringUtils.hasText(keyword), Post::getTitle, keyword)
                .orderByDesc(Post::getCreatedAt));
        result.setRecords(fillPosts(result.getRecords(), userId));
        return result;
    }

    /** 当前登录用户自己的帖子（分页，按发帖时间倒序） */
    public IPage<Post> listMyPosts(long current, long size) {
        LoginUser me = UserContext.require();
        Page<Post> page = new Page<>(current, size);
        IPage<Post> result = postMapper.selectPage(page, Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, NORMAL)
                .eq(Post::getAuthorId, me.getUserId())
                .orderByDesc(Post::getCreatedAt));
        result.setRecords(fillPosts(result.getRecords(), me.getUserId()));
        return result;
    }

    public Post getPostDetail(Long id) {
        Long userId = UserContext.userId();
        Post post = postMapper.selectById(id);
        if (post == null || DELETED.equals(post.getStatus())) {
            throw new BusinessException(404, "帖子不存在或已删除");
        }
        return fillPosts(Collections.singletonList(post), userId).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long id) {
        LoginUser current = UserContext.require();
        Post post = postMapper.selectById(id);
        if (post == null || DELETED.equals(post.getStatus())) {
            throw new BusinessException(404, "帖子不存在或已删除");
        }
        if (!current.isAdmin() && !current.getUserId().equals(post.getAuthorId())
                && !(post.getGroupId() != null && groupService.isModerator(post.getGroupId(), current.getUserId()))) {
            throw new BusinessException(403, "只能删除自己发布的帖子");
        }
        post.setStatus(DELETED);
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
    }

    // ============================== 媒体上传 ==============================

    /** 上传帖子图片/视频，返回可直接访问的相对 URL */
    public String uploadMedia(MultipartFile file, String type) {
        LoginUser current = UserContext.require();
        boolean isVideo = "video".equals(type);
        if (!isVideo && !"image".equals(type)) {
            throw new BusinessException(400, "type 仅支持 image / video");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择文件");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.lastIndexOf('.') > -1) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        Set<String> allowed = isVideo ? VIDEO_EXT : IMAGE_EXT;
        if (!allowed.contains(ext)) {
            throw new BusinessException(400, "不支持的文件格式：" + (ext.isEmpty() ? "未知" : ext)
                    + "，" + (isVideo ? "视频支持 " + VIDEO_EXT : "图片支持 " + IMAGE_EXT));
        }
        String filename = (isVideo ? "video_" : "image_") + current.getUserId()
                + "_" + System.currentTimeMillis() + "." + ext;
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename).toFile());
        } catch (IOException e) {
            throw new BusinessException(500, "文件保存失败：" + e.getMessage());
        }
        return "/uploads/" + filename;
    }

    // ============================== 评论 ==============================

    @Transactional(rollbackFor = Exception.class)
    public Comment createComment(Long postId, CommentCreateRequest req) {
        LoginUser current = UserContext.require();
        Post post = postMapper.selectById(postId);
        if (post == null || DELETED.equals(post.getStatus())) {
            throw new BusinessException(404, "帖子不存在或已删除");
        }
        Long parentId = req.getParentId();
        if (parentId != null) {
            Comment parent = commentMapper.selectById(parentId);
            if (parent == null || DELETED.equals(parent.getStatus()) || !parent.getPostId().equals(postId)) {
                throw new BusinessException(400, "被回复的评论不存在");
            }
            // 仅一级嵌套：回复子评论时挂到其顶级父评论下
            if (parent.getParentId() != null) {
                parentId = parent.getParentId();
            }
        }
        Comment comment = new Comment();
        comment.setContent(req.getContent());
        comment.setAuthorId(current.getUserId());
        comment.setPostId(postId);
        comment.setParentId(parentId);
        comment.setStatus(NORMAL);
        comment.setCreatedAt(LocalDateTime.now());
        commentMapper.insert(comment);

        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .setSql("comment_count = comment_count + 1")
                .eq(Post::getId, postId));

        return fillComments(Collections.singletonList(comment)).get(0);
    }

    public List<Comment> listComments(Long postId) {
        List<Comment> comments = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getPostId, postId)
                .eq(Comment::getStatus, NORMAL)
                .orderByAsc(Comment::getCreatedAt));
        if (comments.isEmpty()) {
            return Collections.emptyList();
        }
        List<Comment> filled = fillComments(comments);
        Map<Long, Comment> idMap = filled.stream().collect(Collectors.toMap(Comment::getId, Function.identity()));
        List<Comment> roots = new ArrayList<>();
        for (Comment c : filled) {
            if (c.getParentId() == null) {
                roots.add(c);
            } else {
                Comment parent = idMap.get(c.getParentId());
                if (parent != null) {
                    parent.getChildren().add(c);
                } else {
                    roots.add(c);
                }
            }
        }
        return roots;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId) {
        LoginUser current = UserContext.require();
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || DELETED.equals(comment.getStatus())) {
            throw new BusinessException(404, "评论不存在或已删除");
        }
        if (!current.isAdmin() && !current.getUserId().equals(comment.getAuthorId())) {
            throw new BusinessException(403, "只能删除自己发布的评论");
        }
        int removed = 1;
        comment.setStatus(DELETED);
        commentMapper.updateById(comment);
        for (Comment child : commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getParentId, commentId).eq(Comment::getStatus, NORMAL))) {
            child.setStatus(DELETED);
            commentMapper.updateById(child);
            removed++;
        }
        Post post = postMapper.selectById(comment.getPostId());
        if (post != null) {
            post.setCommentCount(Math.max(0, (post.getCommentCount() == null ? 0 : post.getCommentCount()) - removed));
            post.setUpdatedAt(LocalDateTime.now());
            postMapper.updateById(post);
        }
    }

    // ============================== 点赞 ==============================

    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(Long postId) {
        LoginUser current = UserContext.require();
        Post post = postMapper.selectById(postId);
        if (post == null || DELETED.equals(post.getStatus())) {
            throw new BusinessException(404, "帖子不存在或已删除");
        }
        Long userId = current.getUserId();
        Like existing = likeMapper.selectOne(Wrappers.<Like>lambdaQuery()
                .eq(Like::getUserId, userId).eq(Like::getPostId, postId).last("limit 1"));
        if (existing != null) {
            likeMapper.deleteById(existing.getId());
            postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                    .setSql("like_count = CASE WHEN like_count > 0 THEN like_count - 1 ELSE 0 END")
                    .eq(Post::getId, postId));
            return false;
        }
        Like like = new Like();
        like.setUserId(userId);
        like.setPostId(postId);
        like.setCreatedAt(LocalDateTime.now());
        likeMapper.insert(like);
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .setSql("like_count = like_count + 1")
                .eq(Post::getId, postId));
        return true;
    }

    // ============================== 分类 ==============================

    public List<Category> listCategories() {
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery().orderByAsc(Category::getSortOrder));
    }

    // ============================== 私有装配 ==============================

    private List<Post> fillPosts(List<Post> posts, Long userId) {
        if (posts == null || posts.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, User> userMap = mapUsers(posts.stream().map(Post::getAuthorId).collect(Collectors.toSet()));
        Set<Long> categoryIds = posts.stream().map(Post::getCategoryId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Category> catMap = categoryIds.isEmpty() ? Collections.emptyMap()
                : categoryMapper.selectList(Wrappers.<Category>lambdaQuery().in(Category::getId, categoryIds))
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));
        // 吧帖回填吧名/板块名
        Set<Long> groupIds = posts.stream().map(Post::getGroupId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Group> groupMap = groupIds.isEmpty() ? Collections.emptyMap()
                : groupMapper.selectList(Wrappers.<Group>lambdaQuery().in(Group::getId, groupIds))
                .stream().collect(Collectors.toMap(Group::getId, Function.identity()));
        Set<Long> boardIds = posts.stream().map(Post::getBoardId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, GroupBoard> boardMap = boardIds.isEmpty() ? Collections.emptyMap()
                : groupBoardMapper.selectList(Wrappers.<GroupBoard>lambdaQuery().in(GroupBoard::getId, boardIds))
                .stream().collect(Collectors.toMap(GroupBoard::getId, Function.identity()));
        Set<Long> likedIds = userId == null ? Collections.emptySet()
                : likeMapper.selectList(Wrappers.<Like>lambdaQuery()
                        .eq(Like::getUserId, userId)
                        .in(Like::getPostId, posts.stream().map(Post::getId).collect(Collectors.toSet())))
                .stream().map(Like::getPostId).collect(Collectors.toSet());
        // 当前用户关注了哪些作者（详情页/列表页关注按钮状态）
        Set<Long> followedAuthors = followService.followedIdsOf(userId,
                posts.stream().map(Post::getAuthorId).collect(Collectors.toSet()));

        for (Post p : posts) {
            Category c = catMap.get(p.getCategoryId());
            if (c != null) {
                p.setCategoryName(c.getName());
            }
            Group g = groupMap.get(p.getGroupId());
            if (g != null) {
                p.setGroupName(g.getName());
            }
            GroupBoard b = boardMap.get(p.getBoardId());
            if (b != null) {
                p.setBoardName(b.getName());
            }
            User author = userMap.get(p.getAuthorId());
            if (author != null) {
                p.setAuthorNickname(author.getNickname());
                p.setAuthorAvatar(author.getAvatarUrl());
            }
            p.setLiked(likedIds.contains(p.getId()));
            p.setAuthorFollowed(followedAuthors.contains(p.getAuthorId()));
        }
        return posts;
    }

    private List<Comment> fillComments(List<Comment> comments) {
        if (comments == null || comments.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, User> userMap = mapUsers(comments.stream().map(Comment::getAuthorId).collect(Collectors.toSet()));
        for (Comment c : comments) {
            User author = userMap.get(c.getAuthorId());
            if (author != null) {
                c.setAuthorNickname(author.getNickname());
                c.setAuthorAvatar(author.getAvatarUrl());
            }
        }
        return comments;
    }

    private Map<Long, User> mapUsers(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectList(Wrappers.<User>lambdaQuery().in(User::getId, ids))
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
    }
}
