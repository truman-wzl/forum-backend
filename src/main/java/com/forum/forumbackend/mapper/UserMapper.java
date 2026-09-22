package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
