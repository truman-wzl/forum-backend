package com.forum.forumbackend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.exception.BusinessException;
import com.forum.forumbackend.entity.AgentLog;
import com.forum.forumbackend.mapper.AgentLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * AI 生图服务：调用阿里云百炼「通义万相」文生图异步接口，
 * 提交任务 → 轮询结果 → 下载图片落盘到 uploads 目录，返回持久可访问的 /uploads URL。
 * 复用 forum.agent.api-key 同一把密钥（该 key 在公网 DashScope 端点同样可用，已实测）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageService {

    private static final String TYPE = "IMAGE";

    @Value("${forum.agent.api-key:}")
    private String apiKey;

    @Value("${forum.agent.image.synthesis-url}")
    private String synthesisUrl;

    @Value("${forum.agent.image.task-url}")
    private String taskUrl;

    @Value("${forum.agent.image.model:wanx2.1-t2i-turbo}")
    private String model;

    @Value("${forum.agent.image.size:1024*1024}")
    private String size;

    @Value("${forum.upload.dir}")
    private String uploadDir;

    private final AgentLogMapper agentLogMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /** 生成一张图片，保存到 uploads 并返回相对 URL（形如 /uploads/ai_xxx.png）。 */
    public String generate(String prompt) {
        if (!StringUtils.hasText(apiKey)) {
            throw new BusinessException("未配置大模型 API Key，无法生图");
        }
        AgentLog agentLog = new AgentLog();
        agentLog.setUserId(UserContext.userId());
        agentLog.setRequestType(TYPE);
        agentLog.setRequestContent(truncate(prompt, 2000));
        agentLog.setCreatedAt(LocalDateTime.now());
        try {
            String taskId = submitTask(prompt);
            String tempUrl = pollTask(taskId);
            String url = downloadAndSave(tempUrl);
            agentLog.setResponseContent(url);
            agentLog.setStatus("SUCCESS");
            agentLogMapper.insert(agentLog);
            return url;
        } catch (Exception e) {
            agentLog.setResponseContent(e.getMessage());
            agentLog.setStatus("FAILED");
            agentLogMapper.insert(agentLog);
            if (e instanceof BusinessException be) {
                throw be;
            }
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("AI 生图失败", e);
            throw new BusinessException("AI 生图失败：" + e.getMessage());
        }
    }

    /** 提交异步生图任务，返回 task_id。 */
    private String submitTask(String prompt) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.putObject("input").put("prompt", prompt);
        body.putObject("parameters").put("n", 1).put("size", size);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(synthesisUrl))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .header("X-DashScope-Async", "enable")
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            log.error("生图任务提交失败 {}：{}", resp.statusCode(), resp.body());
            throw new BusinessException("生图提交失败：" + dashScopeError(resp.body(), resp.statusCode()));
        }
        String taskId = objectMapper.readTree(resp.body()).path("output").path("task_id").asText("");
        if (!StringUtils.hasText(taskId)) {
            throw new BusinessException("生图未返回任务 ID");
        }
        return taskId;
    }

    /** 轮询任务直至 SUCCEEDED，返回临时图片 URL（带签名、会过期，需尽快下载）。 */
    private String pollTask(String taskId) throws Exception {
        final int maxWaitSeconds = 120;
        int waited = 0;
        while (waited < maxWaitSeconds) {
            Thread.sleep(2000);
            waited += 2;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(taskUrl + taskId))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey)
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                continue; // 偶发查询失败，忽略并继续轮询
            }
            JsonNode output = objectMapper.readTree(resp.body()).path("output");
            String status = output.path("task_status").asText("");
            if ("SUCCEEDED".equals(status)) {
                String url = output.path("results").path(0).path("url").asText("");
                if (!StringUtils.hasText(url)) {
                    throw new BusinessException("生图成功但未返回图片地址");
                }
                return url;
            }
            if ("FAILED".equals(status) || "UNKNOWN".equals(status) || "CANCELED".equals(status)) {
                throw new BusinessException("生图失败：" + output.path("message").asText(status));
            }
            // PENDING / RUNNING 继续等待
        }
        throw new BusinessException("生图超时，请稍后重试");
    }

    /** 下载临时图片并写入 uploads 目录，返回持久相对 URL。 */
    private String downloadAndSave(String tempUrl) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(tempUrl))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();
        HttpResponse<byte[]> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() != 200 || resp.body() == null || resp.body().length == 0) {
            throw new BusinessException("下载生成图片失败（状态码 " + resp.statusCode() + "）");
        }
        String filename = "ai_" + UserContext.userId() + "_" + System.currentTimeMillis() + ".png";
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        Files.write(dir.resolve(filename), resp.body());
        return "/uploads/" + filename;
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** 从 DashScope 错误响应体提取 code/message，拼成人话；解析不出则回退为状态码。 */
    private String dashScopeError(String body, int status) {
        try {
            JsonNode node = objectMapper.readTree(body);
            String code = node.path("code").asText("");
            String msg = node.path("message").asText("");
            if (StringUtils.hasText(code) || StringUtils.hasText(msg)) {
                return ("[" + code + "] " + msg).trim();
            }
        } catch (Exception ignored) {
            // 非 JSON 响应，落到状态码
        }
        return "状态码 " + status;
    }
}
