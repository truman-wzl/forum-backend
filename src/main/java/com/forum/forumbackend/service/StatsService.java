package com.forum.forumbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.forum.forumbackend.common.context.LoginUser;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.dto.RankingItem;
import com.forum.forumbackend.entity.Comment;
import com.forum.forumbackend.entity.Like;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.CommentMapper;
import com.forum.forumbackend.mapper.LikeMapper;
import com.forum.forumbackend.mapper.PostMapper;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 榜单统计：支持全站/我的两种范围，日/周/全部三种时间窗口，热度/点赞/评论三个维度。
 * 日/周窗口按“窗口内新增的点赞、评论”聚合，老帖有新互动也能上榜。
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final String NORMAL = "NORMAL";

    private final PostMapper postMapper;
    private final LikeMapper likeMapper;
    private final CommentMapper commentMapper;
    private final UserMapper userMapper;

    /**
     * 计算榜单。
     *
     * @param scope     site=全站，mine=我的帖子
     * @param window    day=近24小时，week=近7天，all=累计
     * @param dimension heat=热度，like=点赞，comment=评论
     * @param limit     取前 N 条
     */
    public List<RankingItem> ranking(String scope, String window, String dimension, int limit) {
        LoginUser current = UserContext.require();
        boolean mine = "mine".equalsIgnoreCase(scope);
        LocalDateTime since = switch (window == null ? "all" : window.toLowerCase()) {
            case "day" -> LocalDateTime.now().minusDays(1);
            case "week" -> LocalDateTime.now().minusWeeks(1);
            default -> null;
        };

        // 我的帖子 ID 限定范围（全站则为 null 表示不限定）
        List<Long> restrictPostIds = null;
        if (mine) {
            restrictPostIds = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                            .select(Post::getId)
                            .eq(Post::getAuthorId, current.getUserId())
                            .eq(Post::getStatus, NORMAL))
                    .stream().map(Post::getId).toList();
            if (restrictPostIds.isEmpty()) {
                return Collections.emptyList();
            }
        }

        Map<Long, Integer> likeMap = new HashMap<>();
        Map<Long, Integer> commentMap = new HashMap<>();
        Set<Long> candidates = new HashSet<>();

        if (since != null) {
            // 窗口增量：聚合该时间段内新增的点赞 / 评论
            likeMap = groupCount(likeMapper.selectMaps(groupSql("post_id", "created_at", since, restrictPostIds)), likeMap);
            commentMap = groupCount(commentMapper.selectMaps(
                    groupSqlComment("created_at", since, restrictPostIds)), commentMap);
            candidates.addAll(likeMap.keySet());
            candidates.addAll(commentMap.keySet());
        } else {
            // 累计：直接取帖子表当前统计值
            List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                    .eq(Post::getStatus, NORMAL)
                    .eq(mine, Post::getAuthorId, current.getUserId()));
            for (Post p : posts) {
                likeMap.put(p.getId(), nz(p.getLikeCount()));
                commentMap.put(p.getId(), nz(p.getCommentCount()));
                candidates.add(p.getId());
            }
        }

        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }

        // 批量取帖子详情，过滤已删除/不可见的
        Map<Long, Post> postMap = postMapper.selectBatchIds(candidates).stream()
                .filter(p -> NORMAL.equals(p.getStatus()))
                .collect(Collectors.toMap(Post::getId, Function.identity()));

        List<RankingItem> items = new ArrayList<>();
        for (Long pid : postMap.keySet()) {
            Post p = postMap.get(pid);
            int lk = likeMap.getOrDefault(pid, 0);
            int cm = commentMap.getOrDefault(pid, 0);
            int heat = lk + cm * 2;
            RankingItem it = new RankingItem();
            it.setPostId(pid);
            it.setTitle(p.getTitle());
            it.setAuthorId(p.getAuthorId());
            it.setCreatedAt(p.getCreatedAt());
            it.setLikeScore(lk);
            it.setCommentScore(cm);
            it.setHeat(heat);
            it.setMine(p.getAuthorId().equals(current.getUserId()));
            it.setScore(switch (dimension == null ? "heat" : dimension.toLowerCase()) {
                case "like" -> lk;
                case "comment" -> cm;
                default -> heat;
            });
            items.add(it);
        }

        items.sort(Comparator.comparingInt(RankingItem::getScore).reversed()
                .thenComparing(RankingItem::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        List<RankingItem> top = items.stream().limit(Math.max(1, limit)).collect(Collectors.toList());

        fillAuthors(top);
        return top;
    }

    // ==================== 私有辅助 ====================

    private QueryWrapper<Like> groupSql(String col, String timeCol, LocalDateTime since, List<Long> restrict) {
        QueryWrapper<Like> qw = new QueryWrapper<>();
        qw.select(col + " as postId", "count(*) as cnt")
                .ge(timeCol, since)
                .groupBy(col);
        if (restrict != null) {
            qw.in("post_id", restrict);
        }
        return qw;
    }

    private QueryWrapper<Comment> groupSqlComment(String timeCol, LocalDateTime since, List<Long> restrict) {
        QueryWrapper<Comment> qw = new QueryWrapper<>();
        qw.select("post_id as postId", "count(*) as cnt")
                .eq("status", NORMAL)
                .ge(timeCol, since)
                .groupBy("post_id");
        if (restrict != null) {
            qw.in("post_id", restrict);
        }
        return qw;
    }

    private Map<Long, Integer> groupCount(List<Map<String, Object>> rows, Map<Long, Integer> target) {
        for (Map<String, Object> row : rows) {
            Object pid = row.get("postId");
            Object cnt = row.get("cnt");
            if (pid != null && cnt != null) {
                target.put(((Number) pid).longValue(), ((Number) cnt).intValue());
            }
        }
        return target;
    }

    private void fillAuthors(List<RankingItem> items) {
        Set<Long> authorIds = items.stream().map(RankingItem::getAuthorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (authorIds.isEmpty()) {
            return;
        }
        Map<Long, User> userMap = userMapper.selectList(Wrappers.<User>lambdaQuery().in(User::getId, authorIds))
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        for (RankingItem it : items) {
            User u = userMap.get(it.getAuthorId());
            if (u != null) {
                it.setAuthorNickname(u.getNickname());
                it.setAuthorAvatar(u.getAvatarUrl());
            }
        }
    }

    private int nz(Integer v) {
        return v == null ? 0 : v;
    }
}
