package com.forum.forumbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 吧成员实体，映射表 forum_group_member。一人一吧只有一条记录，role 区分权限。
 * UNIQUE(group_id, user_id) 保证不会重复加入。
 */
@Data
@TableName("forum_group_member")
public class GroupMember {

    /** 角色常量：吧主 */
    public static final String ROLE_OWNER = "OWNER";
    /** 角色常量：小吧主 */
    public static final String ROLE_MOD = "MOD";
    /** 角色常量：普通吧友 */
    public static final String ROLE_MEMBER = "MEMBER";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属吧ID */
    private Long groupId;

    /** 成员用户ID */
    private Long userId;

    /** OWNER / MOD / MEMBER */
    private String role;

    private LocalDateTime joinedAt;

    // ===== 以下为非数据库字段，仅用于返回前端 =====

    @TableField(exist = false)
    private String userNickname;

    @TableField(exist = false)
    private String userAvatar;
}
