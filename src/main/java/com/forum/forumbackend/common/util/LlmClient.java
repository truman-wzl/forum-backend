package com.forum.forumbackend.common.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.forum.forumbackend.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 大模型客户端：Java HttpClient 调用 OpenAI 兼容 Chat Completions 接口。
 */
@Slf4j
@Component
public class LlmClient {

    @Value("${forum.agent.base-url}")
    private String baseUrl;

    @Value("${forum.agent.api-key:}")
    private String apiKey;

    @Value("${forum.agent.model:gpt-4o-mini}")
    private String model;

    @Value("${forum.agent.timeout:30000}")
    private long timeout;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * 发起一次对话补全。
     */
    public String chat(String systemPrompt, String userPrompt) {
        if (!StringUtils.hasText(apiKey)) {
            throw new BusinessException("未配置大模型 API Key，请设置 forum.agent.api-key 或环境变量 FORUM_AGENT_API_KEY");
        }
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", model);
            var messages = body.putArray("messages");
            if (StringUtils.hasText(systemPrompt)) {
                messages.addObject().put("role", "system").put("content", systemPrompt);
            }
            messages.addObject().put("role", "user").put("content", userPrompt);
            body.put("temperature", 0.7);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl))
                    .timeout(Duration.ofMillis(timeout))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("大模型返回状态码 {}: {}", response.statusCode(), response.body());
                throw new BusinessException("大模型服务调用失败（状态码 " + response.statusCode() + "）");
            }
            JsonNode content = objectMapper.readTree(response.body())
                    .path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.isNull()) {
                throw new BusinessException("大模型返回内容为空");
            }
            return content.asText();
        } catch (BusinessException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("调用大模型被中断，请稍后重试");
        } catch (Exception e) {
            log.error("调用大模型失败", e);
            throw new BusinessException("调用大模型失败：" + e.getMessage());
        }
    }
}
