package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("forum_agent_log")
public class AgentLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String requestType;
    private String requestContent;
    private String responseContent;
    private String status;
    private LocalDateTime createdAt;
}
