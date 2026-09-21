package com.forum.forumbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 多轮对话式发帖 Agent 返回体。
 * message：Agent 本轮对用户说的话；draft：若已成稿则携带结构化草稿，否则为 null。
 */
@Data
public class AgentChatResponse {

    private String message;

    private Draft draft;

    public AgentChatResponse(String message, Draft draft) {
        this.message = message;
        this.draft = draft;
    }

    /** 结构化发帖草稿：标题、正文、推荐分类名。 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Draft {
        private String title;
        private String content;
        private String categoryName;
    }
}
