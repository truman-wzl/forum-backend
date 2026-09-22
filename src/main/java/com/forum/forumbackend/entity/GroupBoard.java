package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("forum_group_board")
public class GroupBoard {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long groupId;
    private String name;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
