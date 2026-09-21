package com.forum.forumbackend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.util.LlmClient;
import com.forum.forumbackend.dto.AgentChatRequest;
import com.forum.forumbackend.dto.AgentChatResponse;
import com.forum.forumbackend.dto.AssistRequest;
import com.forum.forumbackend.dto.GuideRequest;
import com.forum.forumbackend.dto.SummaryRequest;
import com.forum.forumbackend.entity.AgentLog;
import com.forum.forumbackend.entity.Category;
import com.forum.forumbackend.mapper.AgentLogMapper;
import com.forum.forumbackend.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    private static final String CHAT = "CHAT";

    private final LlmClient llmClient;
    private final AgentLogMapper agentLogMapper;
    private final CategoryMapper categoryMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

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

    /** 多轮对话式发帖润色 Agent。 */
    public AgentChatResponse chat(AgentChatRequest req) {
        List<AgentChatRequest.ChatMessage> history = req.getMessages();
        // 只保留最近 12 条，防超长
        if (history.size() > 12) {
            history = history.subList(history.size() - 12, history.size());
        }
        // 取全部分类名注入提示，保证推荐的是真实存在的板块
        List<String> categoryNames = categoryMapper.selectList(null).stream()
                .map(Category::getName).collect(Collectors.toList());
        String cats = categoryNames.isEmpty() ? "（暂无分类）" : String.join("、", categoryNames);
        String system = "你是「吉智论坛」的发帖润色助手，通过多轮对话帮用户把文案打磨好并整理成可发布的帖子草稿。"
                + "你擅长：润色纠错、拟一个吸引人的标题、根据内容推荐板块分类、按要求调整语气（如幽默/专业/真诚）与篇幅（精简/扩充）。"
                + "可选的板块分类只有：" + cats + "。draft.categoryName 必须严格从这些分类里选一个，不能杜撰。"
                + "每次回复只输出一个 JSON 对象，不要任何多余文字或解释，格式为："
                + "{\"message\":\"你这轮要对用户说的话\",\"draft\":{\"title\":\"标题\",\"content\":\"正文\",\"categoryName\":\"板块名\"} 或 null}。"
                + "当你认为草稿已经成型、值得发布时就填 draft；否则（如仍在澄清、给建议或润色中途）draft 置为 null。";

        List<Map<String, String>> msgs = new ArrayList<>();
        msgs.add(Map.of("role", "system", "content", system));
        for (AgentChatRequest.ChatMessage m : history) {
            String role = "assistant".equals(m.getRole()) ? "assistant" : "user";
            msgs.add(Map.of("role", role, "content", m.getContent()));
        }

        String reqBrief = history.get(history.size() - 1).getContent();
        AgentLog log = new AgentLog();
        log.setUserId(UserContext.userId());
        log.setRequestType(CHAT);
        log.setRequestContent(truncate(reqBrief, 2000));
        log.setCreatedAt(LocalDateTime.now());
        try {
            String raw = llmClient.chat(msgs);
            AgentChatResponse resp = parseChat(raw, categoryNames);
            log.setResponseContent(truncate(raw, 4000));
            log.setStatus("SUCCESS");
            agentLogMapper.insert(log);
            return resp;
        } catch (Exception e) {
            log.setResponseContent(e.getMessage());
            log.setStatus("FAILED");
            agentLogMapper.insert(log);
            throw e;
        }
    }

    /** 健壮解析模型返回：剥离 ```json 围栏、截取首个 JSON 对象；解析失败降级为纯文本 message。 */
    private AgentChatResponse parseChat(String raw, List<String> categoryNames) {
        String text = raw == null ? "" : raw.trim();
        if (text.startsWith("```")) {
            int nl = text.indexOf('\n');
            if (nl >= 0) {
                text = text.substring(nl + 1);
            }
            int fence = text.lastIndexOf("```");
            if (fence >= 0) {
                text = text.substring(0, fence);
            }
            text = text.trim();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            String json = text.substring(start, end + 1);
            try {
                JsonNode node = objectMapper.readTree(json);
                String message = node.path("message").asText("");
                AgentChatResponse.Draft draft = null;
                JsonNode d = node.path("draft");
                if (d.isObject()) {
                    String content = d.path("content").asText("");
                    // 仅当正文非空才算成稿，避免把半成品 draft 当成可发布草稿
                    if (StringUtils.hasText(content)) {
                        String title = d.path("title").asText("");
                        String categoryName = matchCategory(d.path("categoryName").asText(""), categoryNames);
                        draft = new AgentChatResponse.Draft(title, content, categoryName);
                    }
                }
                if (StringUtils.hasText(message) || draft != null) {
                    return new AgentChatResponse(message, draft);
                }
            } catch (Exception ignored) {
                // 落到下面按纯文本处理
            }
        }
        return new AgentChatResponse(raw == null ? "" : raw, null);
    }

    /** 把模型给的分类名匹配到真实分类：先精确，再包含式模糊，都不中则返回 null。 */
    private String matchCategory(String given, List<String> categoryNames) {
        if (!StringUtils.hasText(given)) {
            return null;
        }
        String g = given.trim();
        for (String c : categoryNames) {
            if (c.equals(g)) {
                return c;
            }
        }
        for (String c : categoryNames) {
            if (c.contains(g) || g.contains(c)) {
                return c;
            }
        }
        return null;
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
