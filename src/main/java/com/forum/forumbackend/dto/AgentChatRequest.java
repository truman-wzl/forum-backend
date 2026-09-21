package com.forum.forumbackend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 多轮对话式发帖 Agent 请求体：前端携带完整对话历史（含最后一条用户输入）。
 */
@Data
public class AgentChatRequest {

    @NotEmpty(message = "对话内容不能为空")
    @Valid
    private List<ChatMessage> messages;

    /** 单条对话消息，role 限 user / assistant。 */
    @Data
    public static class ChatMessage {

        @NotBlank(message = "消息角色不能为空")
        private String role;

        @NotBlank(message = "消息内容不能为空")
        private String content;
    }
}
