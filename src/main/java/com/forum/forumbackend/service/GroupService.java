package com.forum.forumbackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.forum.forumbackend.common.context.LoginUser;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.exception.BusinessException;
import com.forum.forumbackend.dto.BoardRequest;
import com.forum.forumbackend.dto.GroupCreateRequest;
import com.forum.forumbackend.dto.GroupUpdateRequest;
import com.forum.forumbackend.entity.Group;
import com.forum.forumbackend.entity.GroupBoard;
import com.forum.forumbackend.entity.GroupMember;
import com.forum.forumbackend.entity.Post;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.GroupBoardMapper;
import com.forum.forumbackend.mapper.GroupMapper;
import com.forum.forumbackend.mapper.GroupMemberMapper;
import com.forum.forumbackend.mapper.PostMapper;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 吧（用户自建社区）业务：创建、广场列表、详情、加入/退出、成员与角色管理、板块管理。
 * 角色体系：OWNER 吧主 / MOD 小吧主 / MEMBER 吧友；member_count 为展示缓存，setSql 原子增减。
 */
@Service
@RequiredArgsConstructor
public class GroupService {

    private static final String NORMAL = "NORMAL";
    private static final String DISBANDED = "DISBANDED";
    private static final String DEFAULT_BOARD = "闲聊";

    private final GroupMapper groupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final GroupBoardMapper groupBoardMapper;
    private final UserMapper userMapper;
    private final PostMapper postMapper;

    // ============================== 吧基础 ==============================

    /** 创建吧：创建者自动成为 OWNER 并计入成员，缺省建「闲聊」板块 */
    @Transactional(rollbackFor = Exception.class)
    public Group create(GroupCreateRequest req) {
        LoginUser current = UserContext.require();
        String name = req.getName().trim();
        if (existsName(name, null)) {
            throw new BusinessException(400, "吧名已存在");
        }
        Group group = new Group();
        group.setName(name);
        group.setDescription(StringUtils.hasText(req.getDescription()) ? req.getDescription().trim() : null);
        group.setOwnerId(current.getUserId());
        group.setMemberCount(1);
        group.setStatus(NORMAL);
        group.setCreatedAt(LocalDateTime.now());
        groupMapper.insert(group);

        GroupMember owner = new GroupMember();
        owner.setGroupId(group.getId());
        owner.setUserId(current.getUserId());
        owner.setRole(GroupMember.ROLE_OWNER);
        owner.setJoinedAt(LocalDateTime.now());
        groupMemberMapper.insert(owner);

        Set<String> boardNames = new LinkedHashSet<>();
        if (req.getBoardNames() != null) {
            req.getBoardNames().stream().filter(StringUtils::hasText).map(String::trim).forEach(boardNames::add);
        }
        if (boardNames.isEmpty()) {
            boardNames.add(DEFAULT_BOARD);
        }
        int order = 0;
        for (String boardName : boardNames) {
            GroupBoard board = new GroupBoard();
            board.setGroupId(group.getId());
            board.setName(boardName);
            board.setSortOrder(order++);
            board.setCreatedAt(LocalDateTime.now());
            groupBoardMapper.insert(board);
        }
        return detail(group.getId());
    }

    /** 吧广场：分页 + 名称/简介关键词搜索，按成员数、创建先后排序 */
    public IPage<Group> listGroups(long page, long size, String keyword) {
        Long userId = UserContext.userId();
        IPage<Group> result = groupMapper.selectPage(new Page<>(page, size), Wrappers.<Group>lambdaQuery()
                .eq(Group::getStatus, NORMAL)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(Group::getName, keyword).or().like(Group::getDescription, keyword))
                .orderByDesc(Group::getMemberCount)
                .orderByAsc(Group::getId));
        fillViews(result.getRecords(), userId, false);
        return result;
    }

    /** 用户加入的吧（userId 空=我自己；供发帖选吧与个人主页展示） */
    public List<Group> listGroupsOfUser(Long userId) {
        LoginUser current = UserContext.require();
        Long target = userId != null ? userId : current.getUserId();
        List<Long> groupIds = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                        .eq(GroupMember::getUserId, target))
                .stream().map(GroupMember::getGroupId).distinct().collect(Collectors.toList());
        if (groupIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Group> groups = groupMapper.selectList(Wrappers.<Group>lambdaQuery()
                .in(Group::getId, groupIds)
                .eq(Group::getStatus, NORMAL)
                .orderByDesc(Group::getMemberCount));
        fillViews(groups, current.getUserId(), false);
        return groups;
    }

    /** 吧详情：含板块列表与我的角色 */
    public Group detail(Long id) {
        Group group = getNormal(id);
        fillViews(Collections.singletonList(group), UserContext.userId(), true);
        return group;
    }

    /** 修改吧资料（仅吧主） */
    @Transactional(rollbackFor = Exception.class)
    public Group update(Long id, GroupUpdateRequest req) {
        requireOwner(id);
        Group group = getNormal(id);
        if (StringUtils.hasText(req.getName())) {
            String name = req.getName().trim();
            if (!name.equals(group.getName()) && existsName(name, id)) {
                throw new BusinessException(400, "吧名已存在");
            }
            group.setName(name);
        }
        if (req.getDescription() != null) {
            group.setDescription(StringUtils.hasText(req.getDescription()) ? req.getDescription().trim() : null);
        }
        if (StringUtils.hasText(req.getAvatarUrl())) {
            group.setAvatarUrl(req.getAvatarUrl().trim());
        }
        groupMapper.updateById(group);
        return detail(id);
    }

    /** 解散吧（仅吧主）：吧不可再访问，存量吧帖保留 */
    @Transactional(rollbackFor = Exception.class)
    public void dismiss(Long id) {
        requireOwner(id);
        Group group = getNormal(id);
        group.setStatus(DISBANDED);
        groupMapper.updateById(group);
    }

    // ============================== 成员与角色 ==============================

    /** 加入吧（幂等：已加入直接返回） */
    @Transactional(rollbackFor = Exception.class)
    public void join(Long id) {
        LoginUser current = UserContext.require();
        getNormal(id);
        if (getRole(id, current.getUserId()) != null) {
            return;
        }
        GroupMember member = new GroupMember();
        member.setGroupId(id);
        member.setUserId(current.getUserId());
        member.setRole(GroupMember.ROLE_MEMBER);
        member.setJoinedAt(LocalDateTime.now());
        groupMemberMapper.insert(member);
        groupMapper.update(null, Wrappers.<Group>lambdaUpdate()
                .setSql("member_count = member_count + 1")
                .eq(Group::getId, id));
    }

    /** 退出吧（吧主不可退出，需先解散） */
    @Transactional(rollbackFor = Exception.class)
    public void quit(Long id) {
        LoginUser current = UserContext.require();
        getNormal(id);
        GroupMember member = findMember(id, current.getUserId());
        if (member == null) {
            throw new BusinessException(400, "尚未加入该吧");
        }
        if (GroupMember.ROLE_OWNER.equals(member.getRole())) {
            throw new BusinessException(400, "吧主不能退出本吧，如需放手请先解散吧");
        }
        groupMemberMapper.deleteById(member.getId());
        decreaseMemberCount(id);
    }

    /** 成员列表（分页，按加入先后，吧主在最前） */
    public IPage<GroupMember> listMembers(Long id, long page, long size) {
        getNormal(id);
        IPage<GroupMember> result = groupMemberMapper.selectPage(new Page<>(page, size),
                Wrappers.<GroupMember>lambdaQuery()
                        .eq(GroupMember::getGroupId, id)
                        .orderByAsc(GroupMember::getId));
        if (!result.getRecords().isEmpty()) {
            Map<Long, User> userMap = mapUsers(result.getRecords().stream()
                    .map(GroupMember::getUserId).collect(Collectors.toSet()));
            for (GroupMember m : result.getRecords()) {
                User u = userMap.get(m.getUserId());
                if (u != null) {
                    m.setUserNickname(u.getNickname());
                    m.setUserAvatar(u.getAvatarUrl());
                }
            }
        }
        return result;
    }

    /** 任命/撤销小吧主（仅吧主） */
    @Transactional(rollbackFor = Exception.class)
    public void setRole(Long id, Long userId, String role) {
        requireOwner(id);
        if (!GroupMember.ROLE_MOD.equals(role) && !GroupMember.ROLE_MEMBER.equals(role)) {
            throw new BusinessException(400, "角色只能设置为 MOD 或 MEMBER");
        }
        GroupMember target = findMember(id, userId);
        if (target == null) {
            throw new BusinessException(404, "该用户不是本吧成员");
        }
        if (GroupMember.ROLE_OWNER.equals(target.getRole())) {
            throw new BusinessException(400, "不能修改吧主的角色");
        }
        target.setRole(role);
        groupMemberMapper.updateById(target);
    }

    /** 移除成员：吧主可踢小吧主/吧友，小吧主仅可踢吧友 */
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long id, Long userId) {
        LoginUser current = UserContext.require();
        if (current.getUserId().equals(userId)) {
            throw new BusinessException(400, "不能移除自己，请使用退出吧");
        }
        String myRole = requireMember(id, current.getUserId());
        GroupMember target = findMember(id, userId);
        if (target == null) {
            throw new BusinessException(404, "该用户不是本吧成员");
        }
        if (GroupMember.ROLE_OWNER.equals(target.getRole())) {
            throw new BusinessException(403, "不能移除吧主");
        }
        if (GroupMember.ROLE_MOD.equals(target.getRole()) && !GroupMember.ROLE_OWNER.equals(myRole)) {
            throw new BusinessException(403, "仅吧主可以移除小吧主");
        }
        groupMemberMapper.deleteById(target.getId());
        decreaseMemberCount(id);
    }

    // ============================== 板块管理 ==============================

    public List<GroupBoard> listBoards(Long id) {
        getNormal(id);
        return groupBoardMapper.selectList(Wrappers.<GroupBoard>lambdaQuery()
                .eq(GroupBoard::getGroupId, id)
                .orderByAsc(GroupBoard::getSortOrder)
                .orderByAsc(GroupBoard::getId));
    }

    /** 新增板块（吧主/小吧主） */
    @Transactional(rollbackFor = Exception.class)
    public GroupBoard addBoard(Long id, BoardRequest req) {
        requireMod(id);
        getNormal(id);
        String name = req.getName().trim();
        if (existsBoardName(id, name, null)) {
            throw new BusinessException(400, "板块已存在");
        }
        int nextOrder = groupBoardMapper.selectList(Wrappers.<GroupBoard>lambdaQuery()
                        .eq(GroupBoard::getGroupId, id))
                .stream().map(GroupBoard::getSortOrder).filter(java.util.Objects::nonNull)
                .max(Integer::compareTo).map(max -> max + 1).orElse(0);
        GroupBoard board = new GroupBoard();
        board.setGroupId(id);
        board.setName(name);
        board.setSortOrder(nextOrder);
        board.setCreatedAt(LocalDateTime.now());
        groupBoardMapper.insert(board);
        return board;
    }

    /** 重命名板块（吧主/小吧主） */
    @Transactional(rollbackFor = Exception.class)
    public void renameBoard(Long id, Long boardId, BoardRequest req) {
        requireMod(id);
        GroupBoard board = getBoardInGroup(id, boardId);
        String name = req.getName().trim();
        if (!name.equals(board.getName()) && existsBoardName(id, name, boardId)) {
            throw new BusinessException(400, "板块已存在");
        }
        board.setName(name);
        groupBoardMapper.updateById(board);
    }

    /** 删除板块（吧主/小吧主）：需板块下无正常帖子，且吧内至少保留一个板块 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBoard(Long id, Long boardId) {
        requireMod(id);
        getBoardInGroup(id, boardId);
        long boardTotal = groupBoardMapper.selectCount(Wrappers.<GroupBoard>lambdaQuery()
                .eq(GroupBoard::getGroupId, id));
        if (boardTotal <= 1) {
            throw new BusinessException(400, "吧内至少保留一个板块");
        }
        long postCount = postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getBoardId, boardId)
                .eq(Post::getStatus, "NORMAL"));
        if (postCount > 0) {
            throw new BusinessException(400, "该板块下还有帖子，无法删除");
        }
        groupBoardMapper.deleteById(boardId);
    }

    // ============================== 对外校验（PostService 复用） ==============================

    /** 吧存在且未解散，否则 404 */
    public Group getNormal(Long id) {
        Group group = groupMapper.selectById(id);
        if (group == null || DISBANDED.equals(group.getStatus())) {
            throw new BusinessException(404, "吧不存在或已解散");
        }
        return group;
    }

    /** 板块存在且属于该吧，否则 400 */
    public GroupBoard getBoardInGroup(Long groupId, Long boardId) {
        GroupBoard board = groupBoardMapper.selectById(boardId);
        if (board == null || !board.getGroupId().equals(groupId)) {
            throw new BusinessException(400, "板块不存在或不属于该吧");
        }
        return board;
    }

    /** 当前用户在吧内的角色，未加入返回 null */
    public String getRole(Long groupId, Long userId) {
        GroupMember member = findMember(groupId, userId);
        return member == null ? null : member.getRole();
    }

    /** 必须是吧成员（吧帖发帖门槛），否则 403 */
    public String requireMember(Long groupId, Long userId) {
        String role = getRole(groupId, userId);
        if (role == null) {
            throw new BusinessException(403, "请先加入该吧再发帖");
        }
        return role;
    }

    /** 当前用户是否为吧主/小吧主（吧帖删帖权限） */
    public boolean isModerator(Long groupId, Long userId) {
        String role = getRole(groupId, userId);
        return GroupMember.ROLE_OWNER.equals(role) || GroupMember.ROLE_MOD.equals(role);
    }

    // ============================== 私有工具 ==============================

    private GroupMember findMember(Long groupId, Long userId) {
        return groupMemberMapper.selectOne(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, groupId)
                .eq(GroupMember::getUserId, userId)
                .last("limit 1"));
    }

    private LoginUser requireOwner(Long id) {
        LoginUser current = UserContext.require();
        getNormal(id);
        if (!GroupMember.ROLE_OWNER.equals(getRole(id, current.getUserId()))) {
            throw new BusinessException(403, "仅吧主可进行该操作");
        }
        return current;
    }

    private void requireMod(Long id) {
        LoginUser current = UserContext.require();
        getNormal(id);
        if (!isModerator(id, current.getUserId())) {
            throw new BusinessException(403, "仅吧主或小吧主可进行该操作");
        }
    }

    private void decreaseMemberCount(Long id) {
        groupMapper.update(null, Wrappers.<Group>lambdaUpdate()
                .setSql("member_count = CASE WHEN member_count > 0 THEN member_count - 1 ELSE 0 END")
                .eq(Group::getId, id));
    }

    private boolean existsName(String name, Long excludeId) {
        return groupMapper.selectCount(Wrappers.<Group>lambdaQuery()
                .eq(Group::getName, name)
                .ne(excludeId != null, Group::getId, excludeId)) > 0;
    }

    private boolean existsBoardName(Long groupId, String name, Long excludeId) {
        return groupBoardMapper.selectCount(Wrappers.<GroupBoard>lambdaQuery()
                .eq(GroupBoard::getGroupId, groupId)
                .eq(GroupBoard::getName, name)
                .ne(excludeId != null, GroupBoard::getId, excludeId)) > 0;
    }

    /** 批量回填 joined/myRole/ownerNickname/boardCount（withBoards 时附板块列表） */
    private void fillViews(List<Group> groups, Long userId, boolean withBoards) {
        if (groups == null || groups.isEmpty()) {
            return;
        }
        Set<Long> groupIds = groups.stream().map(Group::getId).collect(Collectors.toSet());
        Map<Long, String> myRoleMap = userId == null ? Collections.emptyMap()
                : groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                        .eq(GroupMember::getUserId, userId)
                        .in(GroupMember::getGroupId, groupIds))
                .stream().collect(Collectors.toMap(GroupMember::getGroupId, GroupMember::getRole, (a, b) -> a));
        Map<Long, User> ownerMap = mapUsers(groups.stream().map(Group::getOwnerId).collect(Collectors.toSet()));
        Map<Long, Long> boardCountMap = groupBoardMapper.selectList(Wrappers.<GroupBoard>lambdaQuery()
                        .in(GroupBoard::getGroupId, groupIds))
                .stream().collect(Collectors.groupingBy(GroupBoard::getGroupId, Collectors.counting()));
        Map<Long, List<GroupBoard>> boardsMap = withBoards
                ? groupBoardMapper.selectList(Wrappers.<GroupBoard>lambdaQuery()
                        .in(GroupBoard::getGroupId, groupIds)
                        .orderByAsc(GroupBoard::getSortOrder)
                        .orderByAsc(GroupBoard::getId))
                .stream().collect(Collectors.groupingBy(GroupBoard::getGroupId, Collectors.toList()))
                : Collections.emptyMap();
        for (Group g : groups) {
            String role = myRoleMap.get(g.getId());
            g.setMyRole(role);
            g.setJoined(role != null);
            g.setBoardCount(boardCountMap.getOrDefault(g.getId(), 0L).intValue());
            User owner = ownerMap.get(g.getOwnerId());
            if (owner != null) {
                g.setOwnerNickname(owner.getNickname());
            }
            if (withBoards) {
                g.setBoards(new ArrayList<>(boardsMap.getOrDefault(g.getId(), Collections.emptyList())));
            }
        }
    }

    private Map<Long, User> mapUsers(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectList(Wrappers.<User>lambdaQuery().in(User::getId, ids))
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
    }
}
