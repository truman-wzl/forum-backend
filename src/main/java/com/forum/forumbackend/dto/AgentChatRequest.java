package com.forum.forumbackend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class AgentChatRequest {
    @NotEmpty(message = "对话内容不能为空")
    @Valid
    private List<ChatMessage> messages;
    @Data
    public static class ChatMessage {
        @NotBlank(message = "消息角色不能为空")
        private String role;
        @NotBlank(message = "消息内容不能为空")
        private String content;
    }
}
