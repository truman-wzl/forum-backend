package com.forum.forumbackend.service;

import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.util.LlmClient;
import com.forum.forumbackend.dto.AssistRequest;
import com.forum.forumbackend.dto.GuideRequest;
import com.forum.forumbackend.dto.SummaryRequest;
import com.forum.forumbackend.entity.AgentLog;
import com.forum.forumbackend.mapper.AgentLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * Agent 业务：智能摘要、发帖助手、客服导览。调用大模型并记录日志。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private static final String SUMMARY = "SUMMARY";
    private static final String ASSIST = "ASSIST";
    private static final String GUIDE = "GUIDE";

    private final LlmClient llmClient;
    private final AgentLogMapper agentLogMapper;

    public String summary(SummaryRequest req) {
        String system = "你是一个论坛帖子摘要助手。请用一句简洁的中文概括用户给出的帖子正文，不要多余解释。";
        return invoke(SUMMARY, req.getContent(), system, req.getContent());
    }

    public String assist(AssistRequest req) {
        String hint = StringUtils.hasText(req.getCategoryName())
                ? "，帖子将发布在「" + req.getCategoryName() + "」板块" : "";
        String system = "你是一个吉智论坛发帖助手。根据用户给出的关键词，生成一篇帖子草稿，包含一个吸引人的标题和一段正文"
                + hint + "。直接输出草稿内容，不要多余解释。";
        String user = "关键词：" + req.getKeywords();
        return invoke(ASSIST, user, system, user);
    }

    public String guide(GuideRequest req) {
        String system = "你是一个论坛客服导览助手。回答用户关于论坛使用的简单 FAQ 问题（如如何发帖、如何评论、如何点赞等），"
                + "语气友好、简明扼要。若问题与论坛无关，请礼貌说明你只回答论坛相关问题。";
        return invoke(GUIDE, req.getQuestion(), system, req.getQuestion());
    }

    private String invoke(String type, String requestContent, String system, String user) {
        AgentLog log = new AgentLog();
        log.setUserId(UserContext.userId());
        log.setRequestType(type);
        log.setRequestContent(truncate(requestContent, 2000));
        log.setCreatedAt(LocalDateTime.now());
        try {
            String reply = llmClient.chat(system, user);
            log.setResponseContent(reply);
            log.setStatus("SUCCESS");
            agentLogMapper.insert(log);
            return reply;
        } catch (Exception e) {
            log.setResponseContent(e.getMessage());
            log.setStatus("FAILED");
            agentLogMapper.insert(log);
            throw e;
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
