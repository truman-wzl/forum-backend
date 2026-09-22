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

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {
    private final AgentService agentService;
    private final ImageService imageService;
    @PostMapping("/summary")
    public ApiResult<String> summary(@Valid @RequestBody SummaryRequest request) {
        return ApiResult.ok(agentService.summary(request));
    }
    @PostMapping("/assist")
    public ApiResult<String> assist(@Valid @RequestBody AssistRequest request) {
        return ApiResult.ok(agentService.assist(request));
    }
    @PostMapping("/guide")
    public ApiResult<String> guide(@Valid @RequestBody GuideRequest request) {
        return ApiResult.ok(agentService.guide(request));
    }
    @PostMapping("/chat")
    public ApiResult<AgentChatResponse> chat(@Valid @RequestBody AgentChatRequest request) {
        return ApiResult.ok(agentService.chat(request));
    }
    @PostMapping("/image")
    public ApiResult<Map<String, String>> image(@Valid @RequestBody ImageGenRequest request) {
        String url = imageService.generate(request.getPrompt());
        return ApiResult.ok(Map.of("url", url));
    }
}
