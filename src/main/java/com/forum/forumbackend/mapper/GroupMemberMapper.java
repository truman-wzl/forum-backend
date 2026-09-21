package com.forum.forumbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.forum.forumbackend.entity.GroupMember;
import org.apache.ibatis.annotations.Mapper;

/**
 * 吧成员 Mapper。
 */
@Mapper
public interface GroupMemberMapper extends BaseMapper<GroupMember> {
}
