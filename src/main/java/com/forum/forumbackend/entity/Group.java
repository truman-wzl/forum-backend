package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 吧（用户自建社区）实体，映射表 forum_group。带若干非数据库字段用于前端展示。
 */
@Data
@TableName("forum_group")
public class Group {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 吧名（全局唯一） */
    private String name;

    /** 吧简介 */
    private String description;

    /** 吧头像 URL */
    private String avatarUrl;

    /** 吧主用户ID */
    private Long ownerId;

    /** 成员数（展示缓存，含吧主） */
    private Integer memberCount;

    /** NORMAL / DISBANDED */
    private String status;

    private LocalDateTime createdAt;

    // ===== 以下为非数据库字段，仅用于返回前端 =====

    /** 吧主昵称 */
    @TableField(exist = false)
    private String ownerNickname;

    /** 当前登录用户是否已加入 */
    @TableField(exist = false)
    private Boolean joined;

    /** 当前登录用户在本吧的角色：OWNER/MOD/MEMBER，未加入为 null */
    @TableField(exist = false)
    private String myRole;

    /** 板块数（广场卡片展示用） */
    @TableField(exist = false)
    private Integer boardCount;

    /** 吧内板块列表（仅详情接口回填） */
    @TableField(exist = false)
    private List<GroupBoard> boards;
}
