package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 调用日志实体，映射表 forum_agent_log。
 */
@Data
@TableName("forum_agent_log")
public class AgentLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 触发用户ID */
    private Long userId;

    /** 请求类型：SUMMARY / ASSIST / GUIDE */
    private String requestType;

    /** 原始请求内容 */
    private String requestContent;

    /** Agent 回复内容 */
    private String responseContent;

    /** 状态：SUCCESS / FAILED */
    private String status;

    /** 调用时间 */
    private LocalDateTime createdAt;
}
