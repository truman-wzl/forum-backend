-- 1. 创建课设专属数据库
CREATE DATABASE IF NOT EXISTS forum_db
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE forum_db;

-- 2. 用户表
CREATE TABLE forum_user (
                            id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                            student_id    VARCHAR(20) NOT NULL UNIQUE COMMENT '学号',
                            nickname      VARCHAR(50) NOT NULL UNIQUE COMMENT '昵称',
                            email         VARCHAR(100) DEFAULT NULL COMMENT '绑定邮箱（用于验证码注册/找回，允许多账号共用）',
                            password_hash VARCHAR(255) NOT NULL COMMENT '加密密码',
                            role          VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: USER/ADMIN',
                            avatar_url    VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
                            following_count INT NOT NULL DEFAULT 0 COMMENT '关注数（展示缓存）',
                            follower_count  INT NOT NULL DEFAULT 0 COMMENT '粉丝数（展示缓存）',
                            created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 3. 分类表
CREATE TABLE forum_category (
                                id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                                name       VARCHAR(50) NOT NULL UNIQUE COMMENT '分类名',
                                sort_order INT NOT NULL DEFAULT 0 COMMENT '排序权重',
                                created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子分类表';

-- 3.1 吧（用户自建社区）主表
CREATE TABLE forum_group (
                            id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                            name          VARCHAR(50) NOT NULL UNIQUE COMMENT '吧名（全局唯一，解散后也不可复用）',
                            description   VARCHAR(200) DEFAULT NULL COMMENT '吧简介',
                            avatar_url    VARCHAR(255) DEFAULT NULL COMMENT '吧头像URL',
                            owner_id      BIGINT NOT NULL COMMENT '吧主用户ID',
                            member_count  INT NOT NULL DEFAULT 1 COMMENT '成员数（展示缓存，含吧主）',
                            status        VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '状态: NORMAL/DISBANDED',
                            created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT fk_group_owner FOREIGN KEY (owner_id) REFERENCES forum_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='吧（用户自建社区）表';

-- 3.2 吧成员表（一人在一个吧只有一条记录，role 区分吧主/小吧主/吧友）
CREATE TABLE forum_group_member (
                            id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                            group_id   BIGINT NOT NULL COMMENT '所属吧ID',
                            user_id    BIGINT NOT NULL COMMENT '成员用户ID',
                            role       VARCHAR(20) NOT NULL DEFAULT 'MEMBER' COMMENT '角色: OWNER/MOD/MEMBER',
                            joined_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT uk_group_member_pair UNIQUE (group_id, user_id) COMMENT '一人一吧只有一条成员记录',
                            CONSTRAINT fk_gm_group FOREIGN KEY (group_id) REFERENCES forum_group(id),
                            CONSTRAINT fk_gm_user  FOREIGN KEY (user_id)  REFERENCES forum_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='吧成员表';

-- 3.3 吧内板块表（同吧内板块名唯一）
CREATE TABLE forum_group_board (
                            id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                            group_id   BIGINT NOT NULL COMMENT '所属吧ID',
                            name       VARCHAR(50) NOT NULL COMMENT '板块名',
                            sort_order INT NOT NULL DEFAULT 0 COMMENT '排序权重',
                            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT uk_group_board_name UNIQUE (group_id, name),
                            CONSTRAINT fk_gb_group FOREIGN KEY (group_id) REFERENCES forum_group(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='吧内板块表';

-- 4. 帖子表
CREATE TABLE forum_post (
                            id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                            title         VARCHAR(200) NOT NULL COMMENT '标题',
                            content       TEXT NOT NULL COMMENT '正文',
                            image_url     VARCHAR(255) DEFAULT NULL COMMENT '帖子图片URL',
                            video_url     VARCHAR(255) DEFAULT NULL COMMENT '帖子视频URL',
                            category_id   BIGINT DEFAULT NULL COMMENT '分类ID（广场帖必填，吧帖为空）',
                            group_id      BIGINT DEFAULT NULL COMMENT '所属吧ID（吧帖必填，广场帖为空）',
                            board_id      BIGINT DEFAULT NULL COMMENT '所属吧内板块ID',
                            author_id     BIGINT NOT NULL COMMENT '作者ID',
                            like_count    INT NOT NULL DEFAULT 0 COMMENT '点赞数',
                            comment_count INT NOT NULL DEFAULT 0 COMMENT '评论数',
                            status        VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '状态: NORMAL/DELETED',
                            created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            updated_at    DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
                            CONSTRAINT fk_post_category FOREIGN KEY (category_id) REFERENCES forum_category(id),
                            CONSTRAINT fk_post_group    FOREIGN KEY (group_id)    REFERENCES forum_group(id),
                            CONSTRAINT fk_post_board    FOREIGN KEY (board_id)    REFERENCES forum_group_board(id),
                            CONSTRAINT fk_post_author   FOREIGN KEY (author_id)   REFERENCES forum_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子表';

-- 5. 评论表
CREATE TABLE forum_comment (
                               id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                               content    VARCHAR(1000) NOT NULL COMMENT '评论内容',
                               author_id  BIGINT NOT NULL COMMENT '评论者ID',
                               post_id    BIGINT NOT NULL COMMENT '所属帖子ID',
                               parent_id  BIGINT DEFAULT NULL COMMENT '父评论ID(支持嵌套)',
                               status     VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '状态: NORMAL/DELETED',
                               created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_comment_author  FOREIGN KEY (author_id) REFERENCES forum_user(id),
                               CONSTRAINT fk_comment_post    FOREIGN KEY (post_id)   REFERENCES forum_post(id),
                               CONSTRAINT fk_comment_parent  FOREIGN KEY (parent_id) REFERENCES forum_comment(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 6. 点赞表
CREATE TABLE forum_like (
                            id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                            user_id    BIGINT NOT NULL COMMENT '点赞用户ID',
                            post_id    BIGINT NOT NULL COMMENT '被点赞帖子ID',
                            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT uk_user_post UNIQUE (user_id, post_id) COMMENT '一人一赞约束',
                            CONSTRAINT fk_like_user FOREIGN KEY (user_id) REFERENCES forum_user(id),
                            CONSTRAINT fk_like_post FOREIGN KEY (post_id) REFERENCES forum_post(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞表';

-- 6.1 关注关系表（一条有向边：follower 关注了 followee）
CREATE TABLE forum_follow (
                            id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                            follower_id  BIGINT NOT NULL COMMENT '发起关注的用户ID',
                            followee_id  BIGINT NOT NULL COMMENT '被关注的用户ID',
                            created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT uk_follow_pair UNIQUE (follower_id, followee_id) COMMENT '一人对另一人只能关注一次',
                            CONSTRAINT fk_follow_follower FOREIGN KEY (follower_id) REFERENCES forum_user(id),
                            CONSTRAINT fk_follow_followee FOREIGN KEY (followee_id) REFERENCES forum_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关注关系表';

-- 7. Agent调用日志表
CREATE TABLE forum_agent_log (
                                 id               BIGINT AUTO_INCREMENT PRIMARY KEY,
                                 user_id          BIGINT NOT NULL COMMENT '触发用户ID',
                                 request_type     VARCHAR(50) NOT NULL COMMENT '请求类型: SUMMARY/ASSIST/GUIDE',
                                 request_content  VARCHAR(2000) NOT NULL COMMENT '原始请求内容',
                                 response_content LONGTEXT COMMENT 'Agent回复内容',
                                 status           VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' COMMENT '状态: SUCCESS/FAILED',
                                 created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 CONSTRAINT fk_agent_user FOREIGN KEY (user_id) REFERENCES forum_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent调用日志表';

-- 8. 初始化分类数据
INSERT INTO forum_category(name, sort_order) VALUES
                                                 ('趣事', 1),
                                                 ('吐槽', 2),
                                                 ('问答', 3),
                                                 ('分享', 4);

-- ============================================================
-- 增量迁移：已初始化过的旧库只需执行本节（新库直接跑上面的 CREATE 即可）
-- ============================================================
-- ALTER TABLE forum_post MODIFY category_id BIGINT DEFAULT NULL COMMENT '分类ID（广场帖必填，吧帖为空）';
-- ALTER TABLE forum_post ADD COLUMN group_id BIGINT DEFAULT NULL COMMENT '所属吧ID' AFTER category_id;
-- ALTER TABLE forum_post ADD COLUMN board_id BIGINT DEFAULT NULL COMMENT '所属吧内板块ID' AFTER group_id;
-- ALTER TABLE forum_post ADD CONSTRAINT fk_post_group FOREIGN KEY (group_id) REFERENCES forum_group(id);
-- ALTER TABLE forum_post ADD CONSTRAINT fk_post_board FOREIGN KEY (board_id) REFERENCES forum_group_board(id);
-- （forum_group / forum_group_member / forum_group_board 三张 CREATE TABLE 语句旧库也需执行）
