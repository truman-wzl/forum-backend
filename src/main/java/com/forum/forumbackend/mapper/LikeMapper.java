package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.Like;
import org.apache.ibatis.annotations.Mapper;

/**
 * 点赞 Mapper。
 */
@Mapper
public interface LikeMapper extends BaseMapper<Like> {
}
