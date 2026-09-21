package com.forum.forumbackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.dto.BoardRequest;
import com.forum.forumbackend.dto.GroupCreateRequest;
import com.forum.forumbackend.dto.GroupUpdateRequest;
import com.forum.forumbackend.dto.MemberRoleRequest;
import com.forum.forumbackend.entity.Group;
import com.forum.forumbackend.entity.GroupBoard;
import com.forum.forumbackend.entity.GroupMember;
import com.forum.forumbackend.service.GroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 吧（用户自建社区）接口：广场/详情、创建/解散、加入/退出、成员角色、板块管理。
 */
@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;

    /** 创建吧（创建者自动成为吧主） */
    @PostMapping
    public ApiResult<Group> create(@Valid @RequestBody GroupCreateRequest request) {
        return ApiResult.ok("创建成功", groupService.create(request));
    }

    /** 吧广场：分页 + 关键词搜索 */
    @GetMapping
    public ApiResult<IPage<Group>> listGroups(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(groupService.listGroups(page, size, keyword));
    }

    /** 用户加入的吧：缺省查自己，传 userId 则查 TA 的（个人主页用；字面量路径优先于 /{id}） */
    @GetMapping("/mine")
    public ApiResult<List<Group>> listMyGroups(@RequestParam(required = false) Long userId) {
        return ApiResult.ok(groupService.listGroupsOfUser(userId));
    }

    /** 吧详情（含板块列表与我的角色） */
    @GetMapping("/{id}")
    public ApiResult<Group> detail(@PathVariable Long id) {
        return ApiResult.ok(groupService.detail(id));
    }

    /** 修改吧资料（仅吧主） */
    @PutMapping("/{id}")
    public ApiResult<Group> update(@PathVariable Long id, @Valid @RequestBody GroupUpdateRequest request) {
        return ApiResult.ok("保存成功", groupService.update(id, request));
    }

    /** 解散吧（仅吧主） */
    @DeleteMapping("/{id}")
    public ApiResult<Void> dismiss(@PathVariable Long id) {
        groupService.dismiss(id);
        return ApiResult.ok("吧已解散", null);
    }

    /** 加入吧 */
    @PostMapping("/{id}/join")
    public ApiResult<Void> join(@PathVariable Long id) {
        groupService.join(id);
        return ApiResult.ok("已加入", null);
    }

    /** 退出吧 */
    @PostMapping("/{id}/quit")
    public ApiResult<Void> quit(@PathVariable Long id) {
        groupService.quit(id);
        return ApiResult.ok("已退出", null);
    }

    // ===== 成员管理 =====

    /** 成员列表（分页） */
    @GetMapping("/{id}/members")
    public ApiResult<IPage<GroupMember>> listMembers(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResult.ok(groupService.listMembers(id, page, size));
    }

    /** 任命/撤销小吧主（仅吧主，role：MOD/MEMBER） */
    @PutMapping("/{id}/members/{userId}/role")
    public ApiResult<Void> setRole(@PathVariable Long id, @PathVariable Long userId,
                                   @Valid @RequestBody MemberRoleRequest request) {
        groupService.setRole(id, userId, request.getRole());
        return ApiResult.ok("操作成功", null);
    }

    /** 移除成员（吧主可踢小吧主/吧友，小吧主仅可踢吧友） */
    @DeleteMapping("/{id}/members/{userId}")
    public ApiResult<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        groupService.removeMember(id, userId);
        return ApiResult.ok("已移除该成员", null);
    }

    // ===== 板块管理 =====

    /** 板块列表 */
    @GetMapping("/{id}/boards")
    public ApiResult<List<GroupBoard>> listBoards(@PathVariable Long id) {
        return ApiResult.ok(groupService.listBoards(id));
    }

    /** 新增板块（吧主/小吧主） */
    @PostMapping("/{id}/boards")
    public ApiResult<GroupBoard> addBoard(@PathVariable Long id, @Valid @RequestBody BoardRequest request) {
        return ApiResult.ok("板块已创建", groupService.addBoard(id, request));
    }

    /** 重命名板块（吧主/小吧主） */
    @PutMapping("/{id}/boards/{boardId}")
    public ApiResult<Void> renameBoard(@PathVariable Long id, @PathVariable Long boardId,
                                       @Valid @RequestBody BoardRequest request) {
        groupService.renameBoard(id, boardId, request);
        return ApiResult.ok("已重命名", null);
    }

    /** 删除板块（吧主/小吧主，需板块下无帖子） */
    @DeleteMapping("/{id}/boards/{boardId}")
    public ApiResult<Void> deleteBoard(@PathVariable Long id, @PathVariable Long boardId) {
        groupService.deleteBoard(id, boardId);
        return ApiResult.ok("板块已删除", null);
    }
}
