package com.forum.forumbackend.controller;

import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.dto.AgentChatRequest;
import com.forum.forumbackend.dto.AgentChatResponse;
import com.forum.forumbackend.dto.AssistRequest;
import com.forum.forumbackend.dto.GuideRequest;
import com.forum.forumbackend.dto.SummaryRequest;
import com.forum.forumbackend.service.AgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Agent 接口：智能摘要、发帖助手、客服导览（均需 Token）。
 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    /** 智能摘要 */
    @PostMapping("/summary")
    public ApiResult<String> summary(@Valid @RequestBody SummaryRequest request) {
        return ApiResult.ok(agentService.summary(request));
    }

    /** 发帖助手 */
    @PostMapping("/assist")
    public ApiResult<String> assist(@Valid @RequestBody AssistRequest request) {
        return ApiResult.ok(agentService.assist(request));
    }

    /** 客服导览 */
    @PostMapping("/guide")
    public ApiResult<String> guide(@Valid @RequestBody GuideRequest request) {
        return ApiResult.ok(agentService.guide(request));
    }

    /** 多轮对话式发帖润色 Agent */
    @PostMapping("/chat")
    public ApiResult<AgentChatResponse> chat(@Valid @RequestBody AgentChatRequest request) {
        return ApiResult.ok(agentService.chat(request));
    }
}
