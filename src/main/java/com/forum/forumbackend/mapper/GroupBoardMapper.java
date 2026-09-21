package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.GroupBoard;
import org.apache.ibatis.annotations.Mapper;

/**
 * 吧内板块 Mapper。
 */
@Mapper
public interface GroupBoardMapper extends BaseMapper<GroupBoard> {
}
