package com.forum.forumbackend.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.forum.forumbackend.common.context.LoginUser;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.exception.BusinessException;
import com.forum.forumbackend.dto.UserBriefVO;
import com.forum.forumbackend.dto.UserProfileVO;
import com.forum.forumbackend.entity.Follow;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.FollowMapper;
import com.forum.forumbackend.mapper.PostMapper;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 关注/粉丝业务。单张 forum_follow 有向边表：follower 关注 followee。
 * 关注列表 = WHERE follower_id=me；粉丝列表 = WHERE followee_id=me。
 * forum_user 上的两个计数列作展示缓存，随关注/取关原子增减。
 */
@Service
@RequiredArgsConstructor
public class FollowService {

    private static final String NORMAL = "NORMAL";

    private final FollowMapper followMapper;
    private final UserMapper userMapper;
    private final PostMapper postMapper;

    /** 关注/取关切换，返回操作后是否为「已关注」 */
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleFollow(Long followeeId) {
        LoginUser current = UserContext.require();
        Long meId = current.getUserId();
        if (meId.equals(followeeId)) {
            throw new BusinessException(400, "不能关注自己");
        }
        User target = userMapper.selectById(followeeId);
        if (target == null) {
            throw new BusinessException(404, "用户不存在");
        }
        Follow existing = followMapper.selectOne(Wrappers.<Follow>lambdaQuery()
                .eq(Follow::getFollowerId, meId)
                .eq(Follow::getFolloweeId, followeeId)
                .last("limit 1"));
        if (existing != null) {
            followMapper.deleteById(existing.getId());
            decrement(meId, followeeId);
            return false;
        }
        Follow follow = new Follow();
        follow.setFollowerId(meId);
        follow.setFolloweeId(followeeId);
        follow.setCreatedAt(LocalDateTime.now());
        followMapper.insert(follow);
        increment(meId, followeeId);
        return true;
    }

    /** 用户公开主页资料 */
    public UserProfileVO getProfile(Long userId) {
        Long meId = UserContext.userId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setStudentId(user.getStudentId());
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(user.getAvatarUrl());
        vo.setRole(user.getRole());
        vo.setCreatedAt(user.getCreatedAt());
        vo.setFollowingCount(nz(user.getFollowingCount()));
        vo.setFollowerCount(nz(user.getFollowerCount()));
        vo.setPostCount(Math.toIntExact(postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getAuthorId, userId).eq(Post::getStatus, NORMAL))));
        boolean self = meId != null && meId.equals(userId);
        vo.setSelf(self);
        vo.setFollowedByMe(!self && isFollowing(meId, userId));
        return vo;
    }

    /** 粉丝列表：关注了 userId 的人 */
    public List<UserBriefVO> listFollowers(Long userId) {
        return listRelated(true, userId);
    }

    /** 关注列表：userId 关注的人 */
    public List<UserBriefVO> listFollowing(Long userId) {
        return listRelated(false, userId);
    }

    /** 批量：给定候选用户集合，返回当前登录用户已关注的那些 ID（供帖子列表标注作者是否已关注） */
    public Set<Long> followedIdsOf(Long followerId, Collection<Long> candidateIds) {
        if (followerId == null || candidateIds == null || candidateIds.isEmpty()) {
            return Collections.emptySet();
        }
        return followMapper.selectList(Wrappers.<Follow>lambdaQuery()
                        .eq(Follow::getFollowerId, followerId)
                        .in(Follow::getFolloweeId, candidateIds))
                .stream().map(Follow::getFolloweeId).collect(Collectors.toSet());
    }

    // ==================== 私有 ====================

    /**
     * @param followers true=取 userId 的粉丝（按 followee 查），false=取 userId 的关注（按 follower 查）
     */
    private List<UserBriefVO> listRelated(boolean followers, Long userId) {
        Long meId = UserContext.userId();
        List<Follow> edges = followMapper.selectList(Wrappers.<Follow>lambdaQuery()
                .eq(followers ? Follow::getFolloweeId : Follow::getFollowerId, userId)
                .orderByDesc(Follow::getCreatedAt));
        if (edges.isEmpty()) {
            return Collections.emptyList();
        }
        // 关注列表要展示「被关注者」，粉丝列表要展示「关注者」
        Set<Long> peerIds = edges.stream()
                .map(e -> followers ? e.getFollowerId() : e.getFolloweeId())
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectList(Wrappers.<User>lambdaQuery().in(User::getId, peerIds))
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        Set<Long> iFollow = followedIdsOf(meId, peerIds);

        List<UserBriefVO> list = new ArrayList<>();
        for (Follow e : edges) {
            Long peerId = followers ? e.getFollowerId() : e.getFolloweeId();
            User u = userMap.get(peerId);
            if (u == null) {
                continue;
            }
            UserBriefVO vo = new UserBriefVO();
            vo.setId(u.getId());
            vo.setStudentId(u.getStudentId());
            vo.setNickname(u.getNickname());
            vo.setAvatarUrl(u.getAvatarUrl());
            vo.setFollowingCount(nz(u.getFollowingCount()));
            vo.setFollowerCount(nz(u.getFollowerCount()));
            vo.setRelatedAt(e.getCreatedAt());
            vo.setFollowedByMe(peerId.equals(meId) || iFollow.contains(peerId));
            list.add(vo);
        }
        return list;
    }

    private boolean isFollowing(Long followerId, Long followeeId) {
        if (followerId == null) {
            return false;
        }
        return followMapper.exists(Wrappers.<Follow>lambdaQuery()
                .eq(Follow::getFollowerId, followerId)
                .eq(Follow::getFolloweeId, followeeId));
    }

    private void increment(Long meId, Long followeeId) {
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .setSql("following_count = following_count + 1").eq(User::getId, meId));
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .setSql("follower_count = follower_count + 1").eq(User::getId, followeeId));
    }

    private void decrement(Long meId, Long followeeId) {
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .setSql("following_count = CASE WHEN following_count > 0 THEN following_count - 1 ELSE 0 END")
                .eq(User::getId, meId));
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .setSql("follower_count = CASE WHEN follower_count > 0 THEN follower_count - 1 ELSE 0 END")
                .eq(User::getId, followeeId));
    }

    private int nz(Integer v) {
        return v == null ? 0 : v;
    }
}
