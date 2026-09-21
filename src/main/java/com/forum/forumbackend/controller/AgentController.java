package com.forum.forumbackend.controller;

import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.dto.AgentChatRequest;
import com.forum.forumbackend.dto.AgentChatResponse;
import com.forum.forumbackend.dto.AssistRequest;
import com.forum.forumbackend.dto.GuideRequest;
import com.forum.forumbackend.dto.ImageGenRequest;
import com.forum.forumbackend.dto.SummaryRequest;
import com.forum.forumbackend.service.AgentService;
import com.forum.forumbackend.service.ImageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Agent 接口：智能摘要、发帖助手、客服导览（均需 Token）。
 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final ImageService imageService;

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

    /** AI 生图（通义万相）：传入画面描述，返回 { url } */
    @PostMapping("/image")
    public ApiResult<Map<String, String>> image(@Valid @RequestBody ImageGenRequest request) {
        String url = imageService.generate(request.getPrompt());
        return ApiResult.ok(Map.of("url", url));
    }
}
