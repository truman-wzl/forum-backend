package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.AgentLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * Agent 调用日志 Mapper。
 */
@Mapper
public interface AgentLogMapper extends BaseMapper<AgentLog> {
}
