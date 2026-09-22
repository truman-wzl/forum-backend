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

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {
    private final GroupService groupService;

    @PostMapping
    public ApiResult<Group> create(@Valid @RequestBody GroupCreateRequest request) {
        return ApiResult.ok("创建成功", groupService.create(request));
    }
    @GetMapping
    public ApiResult<IPage<Group>> listGroups(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(groupService.listGroups(page, size, keyword));
    }
    @GetMapping("/mine")
    public ApiResult<List<Group>> listMyGroups(@RequestParam(required = false) Long userId) {
        return ApiResult.ok(groupService.listGroupsOfUser(userId));
    }
    @GetMapping("/{id}")
    public ApiResult<Group> detail(@PathVariable Long id) {
        return ApiResult.ok(groupService.detail(id));
    }
    @PutMapping("/{id}")
    public ApiResult<Group> update(@PathVariable Long id, @Valid @RequestBody GroupUpdateRequest request) {
        return ApiResult.ok("保存成功", groupService.update(id, request));
    }
    @DeleteMapping("/{id}")
    public ApiResult<Void> dismiss(@PathVariable Long id) {
        groupService.dismiss(id);
        return ApiResult.ok("吧已解散", null);
    }
    @PostMapping("/{id}/join")
    public ApiResult<Void> join(@PathVariable Long id) {
        groupService.join(id);
        return ApiResult.ok("已加入", null);
    }
    @PostMapping("/{id}/quit")
    public ApiResult<Void> quit(@PathVariable Long id) {
        groupService.quit(id);
        return ApiResult.ok("已退出", null);
    }

    @GetMapping("/{id}/members")
    public ApiResult<IPage<GroupMember>> listMembers(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResult.ok(groupService.listMembers(id, page, size));
    }
    @PutMapping("/{id}/members/{userId}/role")
    public ApiResult<Void> setRole(@PathVariable Long id, @PathVariable Long userId,
                                   @Valid @RequestBody MemberRoleRequest request) {
        groupService.setRole(id, userId, request.getRole());
        return ApiResult.ok("操作成功", null);
    }
    @DeleteMapping("/{id}/members/{userId}")
    public ApiResult<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        groupService.removeMember(id, userId);
        return ApiResult.ok("已移除该成员", null);
    }

    @GetMapping("/{id}/boards")
    public ApiResult<List<GroupBoard>> listBoards(@PathVariable Long id) {
        return ApiResult.ok(groupService.listBoards(id));
    }
    @PostMapping("/{id}/boards")
    public ApiResult<GroupBoard> addBoard(@PathVariable Long id, @Valid @RequestBody BoardRequest request) {
        return ApiResult.ok("板块已创建", groupService.addBoard(id, request));
    }
    @PutMapping("/{id}/boards/{boardId}")
    public ApiResult<Void> renameBoard(@PathVariable Long id, @PathVariable Long boardId,
                                       @Valid @RequestBody BoardRequest request) {
        groupService.renameBoard(id, boardId, request);
        return ApiResult.ok("已重命名", null);
    }
    @DeleteMapping("/{id}/boards/{boardId}")
    public ApiResult<Void> deleteBoard(@PathVariable Long id, @PathVariable Long boardId) {
        groupService.deleteBoard(id, boardId);
        return ApiResult.ok("板块已删除", null);
    }
}
