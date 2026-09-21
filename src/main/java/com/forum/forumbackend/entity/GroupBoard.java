package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 吧内板块实体，映射表 forum_group_board。同吧内板块名唯一（UNIQUE(group_id, name)）。
 */
@Data
@TableName("forum_group_board")
public class GroupBoard {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属吧ID */
    private Long groupId;

    /** 板块名 */
    private String name;

    /** 排序权重 */
    private Integer sortOrder;

    private LocalDateTime createdAt;
}
