package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("forum_group")
public class Group {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    private String avatarUrl;
    private Long ownerId;
    private Integer memberCount;
    private String status;
    private LocalDateTime createdAt;


    @TableField(exist = false)
    private String ownerNickname;
    @TableField(exist = false)
    private Boolean joined;
    @TableField(exist = false)
    private String myRole;
    @TableField(exist = false)
    private Integer boardCount;
    @TableField(exist = false)
    private List<GroupBoard> boards;
}
