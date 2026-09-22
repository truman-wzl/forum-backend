package com.forum.forumbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
public class AgentChatResponse {
    private String message;
    private Draft draft;
    public AgentChatResponse(String message, Draft draft) {
        this.message = message;
        this.draft = draft;
    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Draft {
        private String title;
        private String content;
        private String categoryName;
    }
}
