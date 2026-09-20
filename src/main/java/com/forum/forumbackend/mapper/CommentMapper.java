package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.Comment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评论 Mapper。
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
}
