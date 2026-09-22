package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.Follow;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FollowMapper extends BaseMapper<Follow> {
}
