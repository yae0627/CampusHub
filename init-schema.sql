-- ===================================================================
-- CampusHub 数据库初始化脚本
--
-- 基于后端 JPA 实体自动生成（20 张表）
-- 适用数据库：MySQL 8.0+
-- 字符集：utf8mb4
--
-- 生成依据：
--   domain/           → 领域模型与枚举定义
--   infrastructure/   → JPA 实体映射（@Entity / @Table / @Column）
-- ===================================================================

-- 创建数据库（如尚未创建）
CREATE DATABASE IF NOT EXISTS campushub DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campushub;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ===================================================================
-- 1. users  用户表
--    领域模型：domain/user/model/User.java
--    JPA 实体：infrastructure/user/jpa/UserJpaEntity.java
-- ===================================================================
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users` (
    `user_id`           BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '用户ID（主键）',
    `student_id`        VARCHAR(32)     NOT NULL                 COMMENT '学号（唯一）',
    `password_hash`     VARCHAR(255)    NOT NULL                 COMMENT '密码哈希（BCrypt）',
    `nickname`          VARCHAR(64)     NOT NULL                 COMMENT '用户昵称',
    `campus`            VARCHAR(32)     NOT NULL                 COMMENT '所属校区（枚举：鼓楼/浦口/仙林/苏州）',
    `email`             VARCHAR(128)    DEFAULT NULL             COMMENT '邮箱地址',
    `avatar_url`        VARCHAR(500)    DEFAULT NULL             COMMENT '头像URL',
    `identity`          VARCHAR(32)     NOT NULL DEFAULT 'USER'  COMMENT '身份角色（枚举：POOR/NORMAL/PREMIUM/ADMIN）',
    `status`            VARCHAR(32)     NOT NULL DEFAULT 'ACTIVE' COMMENT '账户状态（枚举：NORMAL/BANNED/LOCKED/DEACTIVATED）',
    `pending_status`    VARCHAR(32)     DEFAULT NULL             COMMENT '待生效状态（管理员封禁待订单清空后自动应用）',
    `registration_date` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `last_login_date`   DATETIME        DEFAULT NULL             COMMENT '最后登录时间',
    `updated_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (`user_id`),
    UNIQUE KEY `uk_student_id` (`student_id`),
    INDEX `idx_nickname` (`nickname`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';


-- ===================================================================
-- 2. images  图片表
--    领域模型：domain/image/model/Image.java
--    JPA 实体：infrastructure/image/jpa/ImageJpaEntity.java
--    注意：Java 字段 uploadedDate 映射数据库列 created_date
-- ===================================================================
DROP TABLE IF EXISTS `images`;
CREATE TABLE `images` (
    `image_id`      BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '图片ID（主键）',
    `uploader_id`   BIGINT          NOT NULL                 COMMENT '上传者ID（关联 users.user_id）',
    `url`           VARCHAR(500)    NOT NULL                 COMMENT '图片访问URL',
    `name`          VARCHAR(255)    NOT NULL                 COMMENT '原始文件名',
    `size`          BIGINT          NOT NULL DEFAULT 0       COMMENT '文件大小（字节）',
    `mime_type`     VARCHAR(64)     NOT NULL                 COMMENT 'MIME 类型（如 image/png）',
    `description`   VARCHAR(500)    DEFAULT NULL             COMMENT '图片描述',
    `created_date`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (`image_id`),
    INDEX `idx_uploader_id` (`uploader_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图片表';


-- ===================================================================
-- 3. contents  内容表（需求 / 资讯统一存储）
--    领域模型：domain/content/model/DemandContent.java
--             domain/content/model/InformationContent.java
--    JPA 实体：infrastructure/content/jpa/ContentJpaEntity.java
--    说明：通过 content_type 字段区分 DEMAND（需求）与 INFORMATION（资讯）
--          tags 列为 JSON，存储标签数组（如 ["跑步","校园"]）
-- ===================================================================
DROP TABLE IF EXISTS `contents`;
CREATE TABLE `contents` (
    `content_id`        BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '内容ID（主键）',
    `content_type`      VARCHAR(32)     NOT NULL                 COMMENT '内容类型（枚举：DEMAND/INFORMATION）',
    `author_id`         BIGINT          NOT NULL                 COMMENT '作者ID（关联 users.user_id）',
    `title`             VARCHAR(200)    NOT NULL                 COMMENT '标题',
    `description`       TEXT            NOT NULL                 COMMENT '正文/描述',
    `tags`              JSON            DEFAULT NULL             COMMENT '标签列表（JSON 数组，如 ["tag1","tag2"]）',
    `campus`            VARCHAR(32)     DEFAULT NULL             COMMENT '限定校区（枚举，资讯类可为空）',
    `location`          VARCHAR(255)    DEFAULT NULL             COMMENT '地点（需求类使用）',
    `reward`            DECIMAL(10,2)   DEFAULT NULL             COMMENT '报酬金额（需求类使用）',
    `deadline`          DATETIME        DEFAULT NULL             COMMENT '截止时间（需求类使用）',
    `is_need_agree`     TINYINT(1)      NOT NULL DEFAULT 1       COMMENT '是否需要发布方审批（1=需要，0=无需）',
    `demand_status`     VARCHAR(32)     DEFAULT NULL             COMMENT '需求状态（枚举：OPEN/IN_PROGRESS/COMPLETED，资讯类为 NULL）',
    `version`           BIGINT          DEFAULT 0                COMMENT '乐观锁版本号',
    `like_count`        BIGINT          NOT NULL DEFAULT 0       COMMENT '点赞数（冗余计数）',
    `comment_count`     BIGINT          NOT NULL DEFAULT 0       COMMENT '评论数（冗余计数）',
    `view_count`        BIGINT          NOT NULL DEFAULT 0       COMMENT '浏览数',
    `favorite_count`    BIGINT          NOT NULL DEFAULT 0       COMMENT '收藏数（冗余计数）',
    `status`            VARCHAR(32)     NOT NULL DEFAULT 'PUBLISHED' COMMENT '内容状态（枚举：PUBLISHED/DELETED/HIDDEN）',
    `created_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (`content_id`),
    INDEX `idx_content_type` (`content_type`),
    INDEX `idx_author_id` (`author_id`),
    INDEX `idx_campus` (`campus`),
    INDEX `idx_demand_status` (`demand_status`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_date` (`created_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容表（需求+资讯统一存储）';


-- ===================================================================
-- 4. content_images  内容-图片关联表
--    JPA 实体：infrastructure/content/jpa/ContentImageJpaEntity.java
--    说明：内容引用独立图片模块的图片，通过此关联表维护引用关系
-- ===================================================================
DROP TABLE IF EXISTS `content_images`;
CREATE TABLE `content_images` (
    `relation_id`   BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '关联ID（主键）',
    `content_id`    BIGINT      NOT NULL                 COMMENT '内容ID（关联 contents.content_id）',
    `image_id`      BIGINT      NOT NULL                 COMMENT '图片ID（关联 images.image_id）',
    `display_order` INT         NOT NULL DEFAULT 0       COMMENT '图片展示顺序',
    `created_date`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`relation_id`),
    INDEX `idx_content_id` (`content_id`),
    INDEX `idx_image_id` (`image_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容-图片关联表';


-- ===================================================================
-- 5. favorites  收藏表
--    JPA 实体：infrastructure/content/jpa/FavoriteJpaEntity.java
--    说明：用户收藏内容，通过 content_type 区分需求/资讯
-- ===================================================================
DROP TABLE IF EXISTS `favorites`;
CREATE TABLE `favorites` (
    `favorite_id`   BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '收藏ID（主键）',
    `user_id`       BIGINT       NOT NULL                 COMMENT '用户ID（关联 users.user_id）',
    `content_id`    BIGINT       NOT NULL                 COMMENT '内容ID（关联 contents.content_id）',
    `content_type`  VARCHAR(32)  NOT NULL                 COMMENT '内容类型（枚举：DEMAND/INFORMATION）',
    `created_date`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (`favorite_id`),
    UNIQUE KEY `uk_user_content` (`user_id`, `content_id`),
    INDEX `idx_content_id` (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收藏表';


-- ===================================================================
-- 6. information_likes  资讯点赞表
--    JPA 实体：infrastructure/content/jpa/InformationLikeJpaEntity.java
--    说明：仅用于资讯点赞，需求不支持点赞功能
-- ===================================================================
DROP TABLE IF EXISTS `information_likes`;
CREATE TABLE `information_likes` (
    `like_id`       BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '点赞ID（主键）',
    `user_id`       BIGINT      NOT NULL                 COMMENT '用户ID（关联 users.user_id）',
    `content_id`    BIGINT      NOT NULL                 COMMENT '资讯ID（关联 contents.content_id，content_type=INFORMATION）',
    `created_date`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`like_id`),
    UNIQUE KEY `uk_user_content` (`user_id`, `content_id`),
    INDEX `idx_content_id` (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资讯点赞表';


-- ===================================================================
-- 7. orders  订单表
--    领域模型：domain/order/model/Order.java
--    JPA 实体：infrastructure/order/jpa/OrderJpaEntity.java
--    说明：complete_flag / cancel_flag 使用位标志（bit 0=client，bit 1=provider）
-- ===================================================================
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders` (
    `order_id`          BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '订单ID（主键）',
    `demand_id`         BIGINT          NOT NULL                 COMMENT '需求ID（关联 contents.content_id）',
    `client_id`         BIGINT          NOT NULL                 COMMENT '发布方用户ID（关联 users.user_id）',
    `provider_id`       BIGINT          DEFAULT NULL             COMMENT '接单方用户ID（关联 users.user_id）',
    `reward`            DECIMAL(10,2)   DEFAULT NULL             COMMENT '订单报酬（冗余自需求）',
    `status`            VARCHAR(32)     NOT NULL DEFAULT 'IN_PROGRESS' COMMENT '订单状态（枚举：IN_PROGRESS/PENDING_REVIEW/COMPLETED/CANCELED/IN_DISPUTE）',
    `complete_flag`     INT             NOT NULL DEFAULT 0       COMMENT '完成确认位标志（bit0=client, bit1=provider, 3=双方）',
    `cancel_flag`       INT             NOT NULL DEFAULT 0       COMMENT '取消确认位标志（bit0=client, bit1=provider, 3=双方）',
    `pending_review_flag` INT           NOT NULL DEFAULT 0       COMMENT '待评价位标志（bit0=client, bit1=provider）',
    `created_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '订单创建时间',
    `accepted_date`     DATETIME        DEFAULT NULL             COMMENT '接单时间',
    `completed_date`        DATETIME        DEFAULT NULL             COMMENT '完成时间',
    `pending_review_date`   DATETIME        DEFAULT NULL             COMMENT '进入待评价状态的时间',
    `canceled_date`         DATETIME        DEFAULT NULL             COMMENT '取消时间',
    `version`           BIGINT          DEFAULT 0                COMMENT '乐观锁版本号',
    PRIMARY KEY (`order_id`),
    INDEX `idx_demand_id` (`demand_id`),
    INDEX `idx_client_id` (`client_id`),
    INDEX `idx_provider_id` (`provider_id`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';


-- ===================================================================
-- 8. order_requests  接单请求表
--    JPA 实体：infrastructure/order/jpa/OrderRequestJpaEntity.java
--    说明：当需求需要发布方审批时，接单方先发起请求，发布方同意后创建订单
-- ===================================================================
DROP TABLE IF EXISTS `order_requests`;
CREATE TABLE `order_requests` (
    `request_id`        BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '请求ID（主键）',
    `demand_id`         BIGINT       NOT NULL                 COMMENT '需求ID（关联 contents.content_id）',
    `client_id`         BIGINT       NOT NULL                 COMMENT '发布方用户ID（关联 users.user_id）',
    `provider_id`       BIGINT       NOT NULL                 COMMENT '申请接单用户ID（关联 users.user_id）',
    `request_message`   TEXT         DEFAULT NULL             COMMENT '申请留言',
    `status`            VARCHAR(32)  NOT NULL DEFAULT 'PENDING' COMMENT '请求状态（枚举：PENDING/APPROVED/REJECTED/CANCELED）',
    `created_date`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '请求创建时间',
    `acted_date`        DATETIME     DEFAULT NULL             COMMENT '处理时间（同意/拒绝/取消）',
    `version`           BIGINT       DEFAULT 0                COMMENT '乐观锁版本号',
    PRIMARY KEY (`request_id`),
    INDEX `idx_demand_id` (`demand_id`),
    INDEX `idx_client_id` (`client_id`),
    INDEX `idx_provider_id` (`provider_id`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='接单请求表';


-- ===================================================================
-- 9. reviews  评价表
--    JPA 实体：infrastructure/review/jpa/ReviewJpaEntity.java
--    说明：订单完成后双方互评，(order_id, from_user_id, to_user_id) 唯一
-- ===================================================================
DROP TABLE IF EXISTS `reviews`;
CREATE TABLE `reviews` (
    `review_id`     BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '评价ID（主键）',
    `order_id`      BIGINT          NOT NULL                 COMMENT '订单ID（关联 orders.order_id）',
    `from_user_id`  BIGINT          NOT NULL                 COMMENT '评价人用户ID（关联 users.user_id）',
    `to_user_id`    BIGINT          NOT NULL                 COMMENT '被评价人用户ID（关联 users.user_id）',
    `rating`        DECIMAL(3,1)    NOT NULL                 COMMENT '评分（1.0 ~ 5.0）',
    `comment`       TEXT            DEFAULT NULL             COMMENT '评价内容',
    `status`        VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE' COMMENT '评价状态（枚举：ACTIVE/DELETED）',
    `created_date`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_date`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    `version`       BIGINT          DEFAULT 0                COMMENT '乐观锁版本号',
    PRIMARY KEY (`review_id`),
    UNIQUE KEY `uk_order_from_to` (`order_id`, `from_user_id`, `to_user_id`),
    INDEX `idx_to_user_id` (`to_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评价表';


-- ===================================================================
-- 10. credits  信用信息表
--     JPA 实体：infrastructure/credit/jpa/CreditJpaEntity.java
--     说明：每个用户一条信用记录，violation_count 记录违规次数
-- ===================================================================
DROP TABLE IF EXISTS `credits`;
CREATE TABLE `credits` (
    `credit_id`         BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '信用ID（主键）',
    `user_id`           BIGINT       NOT NULL                 COMMENT '用户ID（关联 users.user_id，唯一）',
    `credit_score`      DOUBLE       NOT NULL DEFAULT 100.0   COMMENT '信用分（初始 100）',
    `level`             VARCHAR(32)  NOT NULL DEFAULT 'NORMAL' COMMENT '信用等级（枚举：EXCELLENT/GOOD/NORMAL/WARNING/RESTRICTED）',
    `violation_count`   INT          NOT NULL DEFAULT 0       COMMENT '违规次数',
    `updated_date`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (`credit_id`),
    UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='信用信息表';


-- ===================================================================
-- 11. credit_records  信用变动记录表
--     JPA 实体：infrastructure/credit/jpa/CreditRecordJpaEntity.java
--     说明：记录每次信用分变动明细，delta 为变动值（正=加分，负=扣分）
-- ===================================================================
DROP TABLE IF EXISTS `credit_records`;
CREATE TABLE `credit_records` (
    `record_id`     BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '记录ID（主键）',
    `user_id`       BIGINT       NOT NULL                 COMMENT '用户ID（关联 users.user_id）',
    `delta`         DOUBLE       NOT NULL                 COMMENT '变动值（正数加分，负数扣分）',
    `reason`        VARCHAR(32)  NOT NULL                 COMMENT '变动原因（枚举：ORDER_COMPLETE/DISPUTE_LOSE/VIOLATION/ADMIN_ADJUST 等）',
    `related_id`    BIGINT       DEFAULT NULL             COMMENT '关联业务ID（如订单ID、纠纷ID）',
    `created_date`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变动时间',
    PRIMARY KEY (`record_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_created_date` (`created_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='信用变动记录表';


-- ===================================================================
-- 12. comments  评论表
--     JPA 实体：infrastructure/comment/jpa/CommentJpaEntity.java
--     说明：评论可针对内容（CONTENT）或其他评论（COMMENT），parent_comment_id 用于嵌套回复
-- ===================================================================
DROP TABLE IF EXISTS `comments`;
CREATE TABLE `comments` (
    `comment_id`        BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '评论ID（主键）',
    `target_type`       VARCHAR(32)  NOT NULL                 COMMENT '评论目标类型（枚举：CONTENT/COMMENT）',
    `target_id`         BIGINT       NOT NULL                 COMMENT '目标ID（内容ID 或 评论ID）',
    `author_id`         BIGINT       NOT NULL                 COMMENT '作者ID（关联 users.user_id）',
    `parent_comment_id` BIGINT       DEFAULT NULL             COMMENT '父评论ID（关联 comments.comment_id，用于嵌套回复）',
    `text`              TEXT         NOT NULL                 COMMENT '评论内容',
    `like_count`        BIGINT       NOT NULL DEFAULT 0       COMMENT '点赞数（冗余计数）',
    `status`            VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE' COMMENT '评论状态（枚举：ACTIVE/DELETED/HIDDEN）',
    `created_date`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_date`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (`comment_id`),
    INDEX `idx_target` (`target_type`, `target_id`),
    INDEX `idx_author_id` (`author_id`),
    INDEX `idx_parent_comment_id` (`parent_comment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';


-- ===================================================================
-- 13. comment_likes  评论点赞表
--     JPA 实体：infrastructure/comment/jpa/CommentLikeJpaEntity.java
-- ===================================================================
DROP TABLE IF EXISTS `comment_likes`;
CREATE TABLE `comment_likes` (
    `like_id`       BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '点赞ID（主键）',
    `comment_id`    BIGINT      NOT NULL                 COMMENT '评论ID（关联 comments.comment_id）',
    `user_id`       BIGINT      NOT NULL                 COMMENT '用户ID（关联 users.user_id）',
    `created_date`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`like_id`),
    UNIQUE KEY `uk_comment_user` (`comment_id`, `user_id`),
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论点赞表';


-- ===================================================================
-- 14. disputes  纠纷表
--     领域模型：domain/dispute/model/Dispute.java
--     JPA 实体：infrastructure/dispute/jpa/DisputeJpaEntity.java
--     说明：订单纠纷投诉，支持公众投票（supporting_count / opposing_count），
--           管理员裁定后写入 decision + adjudicate_reason，
--           图片通过 dispute_images 关联表独立存储
-- ===================================================================
DROP TABLE IF EXISTS `disputes`;
CREATE TABLE `disputes` (
    `dispute_id`        BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '纠纷ID（主键）',
    `order_id`          BIGINT          NOT NULL                 COMMENT '关联订单ID（关联 orders.order_id）',
    `complainant_id`    BIGINT          NOT NULL                 COMMENT '投诉人ID（关联 users.user_id）',
    `respondent_id`     BIGINT          NOT NULL                 COMMENT '被投诉人ID（关联 users.user_id）',
    `reason`            VARCHAR(500)    NOT NULL                 COMMENT '投诉原因',
    `resolution`        TEXT            DEFAULT NULL             COMMENT '裁决说明（兼容旧字段，同 adjudicate_reason）',
    `decision`          VARCHAR(32)     DEFAULT NULL             COMMENT '裁定结果（枚举：EXECUTE/REJECT，NULL 表示未裁定）',
    `adjudicate_reason` VARCHAR(500)    DEFAULT NULL             COMMENT '裁定理由',
    `status`            VARCHAR(20)     NOT NULL DEFAULT 'OPEN'  COMMENT '纠纷状态（枚举：OPEN 投票中/PROCESSING 处理中/RESOLVED 已解决/REJECTED 已驳回）',
    `supporting_count`  INT             NOT NULL DEFAULT 0       COMMENT '支持（投诉方）票数',
    `opposing_count`    INT             NOT NULL DEFAULT 0       COMMENT '反对（投诉方）票数',
    `created_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `resolved_date`     DATETIME        DEFAULT NULL             COMMENT '解决时间',
    `version`           BIGINT          DEFAULT 0                COMMENT '乐观锁版本号',
    PRIMARY KEY (`dispute_id`),
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_complainant_id` (`complainant_id`),
    INDEX `idx_respondent_id` (`respondent_id`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='纠纷表';


-- ===================================================================
-- 15. dispute_votes  纠纷投票表
--     JPA 实体：infrastructure/dispute/jpa/DisputeVoteJpaEntity.java
--     说明：每个用户对每个纠纷只能投一票，重复投票由应用层覆盖处理
-- ===================================================================
DROP TABLE IF EXISTS `dispute_votes`;
CREATE TABLE `dispute_votes` (
    `vote_id`       BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '投票ID（主键）',
    `dispute_id`    BIGINT       NOT NULL                 COMMENT '纠纷ID（关联 disputes.dispute_id）',
    `voter_id`      BIGINT       NOT NULL                 COMMENT '投票人ID（关联 users.user_id）',
    `vote_type`     VARCHAR(10)  NOT NULL                 COMMENT '投票类型（枚举：SUPPORT 支持投诉方/OPPOSE 反对投诉方）',
    `created_date`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投票时间',
    `version`       BIGINT       DEFAULT 0                COMMENT '乐观锁版本号',
    PRIMARY KEY (`vote_id`),
    UNIQUE KEY `uk_dispute_voter` (`dispute_id`, `voter_id`),
    INDEX `idx_voter_id` (`voter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='纠纷投票表';


-- ===================================================================
-- 16. dispute_images  纠纷-图片关联表
--     JPA 实体：infrastructure/dispute/jpa/DisputeImageJpaEntity.java
--     说明：纠纷引用独立图片模块的图片，通过此关联表维护引用关系
-- ===================================================================
DROP TABLE IF EXISTS `dispute_images`;
CREATE TABLE `dispute_images` (
    `relation_id`   BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '关联ID（主键）',
    `dispute_id`    BIGINT      NOT NULL                 COMMENT '纠纷ID（关联 disputes.dispute_id）',
    `image_id`      BIGINT      NOT NULL                 COMMENT '图片ID（关联 images.image_id）',
    `display_order` INT         NOT NULL DEFAULT 0       COMMENT '图片展示顺序',
    `created_date`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`relation_id`),
    INDEX `idx_dispute_id` (`dispute_id`),
    INDEX `idx_image_id` (`image_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='纠纷-图片关联表';


-- ===================================================================
-- 17. reports  举报表
--     领域模型：domain/report/model/Report.java
--     JPA 实体：infrastructure/report/jpa/ReportJpaEntity.java
--     说明：举报目标通过 target_type 区分（CONTENT/USER/COMMENT），
--           图片通过 report_images 关联表独立存储
-- ===================================================================
DROP TABLE IF EXISTS `reports`;
CREATE TABLE `reports` (
    `report_id`         BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '举报ID（主键）',
    `reporter_id`       BIGINT          NOT NULL                 COMMENT '举报人ID（关联 users.user_id）',
    `target_type`       VARCHAR(32)     NOT NULL                 COMMENT '举报目标类型（枚举：CONTENT/USER/COMMENT）',
    `target_id`         BIGINT          NOT NULL                 COMMENT '举报目标ID',
    `reason`            VARCHAR(500)    NOT NULL                 COMMENT '举报原因',
    `status`            VARCHAR(32)     NOT NULL DEFAULT 'PENDING' COMMENT '举报状态（枚举：PENDING/APPROVED/DISMISSED）',
    `decision`          VARCHAR(32)     DEFAULT NULL             COMMENT '裁定结果（枚举：EXECUTE 确认违规/REJECT 驳回举报）',
    `adjudicate_reason` VARCHAR(500)    DEFAULT NULL             COMMENT '裁定理由',
    `handler_id`        BIGINT          DEFAULT NULL             COMMENT '处理人ID（关联 users.user_id，管理员）',
    `created_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
    `handled_date`      DATETIME        DEFAULT NULL             COMMENT '处理时间',
    PRIMARY KEY (`report_id`),
    INDEX `idx_reporter_id` (`reporter_id`),
    INDEX `idx_target` (`target_type`, `target_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_handler_id` (`handler_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='举报表';


-- ===================================================================
-- 18. report_images  举报-图片关联表
--     JPA 实体：infrastructure/report/jpa/ReportImageJpaEntity.java
--     说明：举报引用独立图片模块的图片，通过此关联表维护引用关系
-- ===================================================================
DROP TABLE IF EXISTS `report_images`;
CREATE TABLE `report_images` (
    `relation_id`   BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '关联ID（主键）',
    `report_id`     BIGINT      NOT NULL                 COMMENT '举报ID（关联 reports.report_id）',
    `image_id`      BIGINT      NOT NULL                 COMMENT '图片ID（关联 images.image_id）',
    `display_order` INT         NOT NULL DEFAULT 0       COMMENT '图片展示顺序',
    `created_date`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`relation_id`),
    INDEX `idx_report_id` (`report_id`),
    INDEX `idx_image_id` (`image_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='举报-图片关联表';


-- ===================================================================
-- 19. notifications  通知表
--     领域模型：domain/message/model/Notification.java
--     JPA 实体：infrastructure/message/jpa/NotificationJpaEntity.java
-- ===================================================================
DROP TABLE IF EXISTS `notifications`;
CREATE TABLE `notifications` (
    `notification_id`   BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '通知ID（主键）',
    `recipient_id`      BIGINT          NOT NULL                 COMMENT '接收者ID（关联 users.user_id）',
    `type`              VARCHAR(50)     NOT NULL                 COMMENT '通知类型（枚举：ORDER_NOTIFICATION/CREDIT_NOTIFICATION/SYSTEM_NOTIFICATION/CONFLICT_NOTIFICATION）',
    `title`             VARCHAR(255)    NOT NULL                 COMMENT '通知标题',
    `content`           TEXT            NOT NULL                 COMMENT '通知内容',
    `is_read`           TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '是否已读（0=未读，1=已读）',
    `related_id`        BIGINT          DEFAULT NULL             COMMENT '关联业务ID（如订单ID、评价ID等）',
    `created_date`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`notification_id`),
    INDEX `idx_recipient_id` (`recipient_id`),
    INDEX `idx_type` (`type`),
    INDEX `idx_is_read` (`is_read`),
    INDEX `idx_created_date` (`created_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知表';


-- ===================================================================
-- 20. conversations  会话表
--     领域模型：domain/message/model/Conversation.java
--     JPA 实体：infrastructure/message/jpa/ConversationJpaEntity.java
--     说明：user_id_1 < user_id_2 保证两个用户间只有一条会话记录
-- ===================================================================
DROP TABLE IF EXISTS `conversations`;
CREATE TABLE `conversations` (
    `conversation_id`   BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '会话ID（主键）',
    `user_id_1`         BIGINT      NOT NULL                 COMMENT '参与者1（较小者）',
    `user_id_2`         BIGINT      NOT NULL                 COMMENT '参与者2（较大者）',
    `last_message_id`   BIGINT      DEFAULT NULL             COMMENT '最后消息ID（关联 messages.message_id）',
    `last_message_time` DATETIME    DEFAULT NULL             COMMENT '最后消息时间',
    `created_date`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_date`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (`conversation_id`),
    UNIQUE KEY `uk_user_pair` (`user_id_1`, `user_id_2`),
    INDEX `idx_user_id_1` (`user_id_1`),
    INDEX `idx_user_id_2` (`user_id_2`),
    INDEX `idx_last_message_time` (`last_message_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话表';


-- ===================================================================
-- 21. messages  消息表
--     领域模型：domain/message/model/Message.java
--     JPA 实体：infrastructure/message/jpa/MessageJpaEntity.java
--     说明：软删除字段分别记录发送者和接收者的删除状态，互不影响
-- ===================================================================
DROP TABLE IF EXISTS `messages`;
CREATE TABLE `messages` (
    `message_id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '消息ID（主键）',
    `conversation_id`       BIGINT          NOT NULL                 COMMENT '会话ID（关联 conversations.conversation_id）',
    `sender_id`             BIGINT          NOT NULL                 COMMENT '发送者ID（关联 users.user_id）',
    `receiver_id`           BIGINT          NOT NULL                 COMMENT '接收者ID（关联 users.user_id）',
    `content`               TEXT            NOT NULL                 COMMENT '消息内容',
    `type`                  VARCHAR(50)     NOT NULL DEFAULT 'TEXT'  COMMENT '消息类型（枚举：TEXT/ORDER_NOTIFICATION/CREDIT_NOTIFICATION/SYSTEM_NOTIFICATION/CONFLICT_NOTIFICATION）',
    `is_read`               TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '接收者是否已读（0=未读，1=已读）',
    `is_recalled`           TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '是否已撤回（0=正常，1=已撤回）',
    `is_deleted_by_sender`  TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '发送者是否删除（0=未删除，1=已删除）',
    `is_deleted_by_receiver` TINYINT(1)     NOT NULL DEFAULT 0       COMMENT '接收者是否删除（0=未删除，1=已删除）',
    `send_time`             DATETIME        NOT NULL                 COMMENT '发送时间',
    `created_date`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`message_id`),
    INDEX `idx_conversation_id` (`conversation_id`),
    INDEX `idx_sender_id` (`sender_id`),
    INDEX `idx_receiver_id` (`receiver_id`),
    INDEX `idx_type` (`type`),
    INDEX `idx_send_time` (`send_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息表';


-- ===================================================================
-- 22. message_images  消息-图片关联表
-- ===================================================================
DROP TABLE IF EXISTS `message_images`;
CREATE TABLE `message_images` (
    `relation_id`   BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '关联ID（主键）',
    `message_id`    BIGINT      NOT NULL                 COMMENT '消息ID（关联 messages.message_id）',
    `image_id`      BIGINT      NOT NULL                 COMMENT '图片ID（关联 images.image_id）',
    `display_order` INT         NOT NULL DEFAULT 0       COMMENT '图片展示顺序',
    `created_date`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`relation_id`),
    INDEX `idx_message_id` (`message_id`),
    INDEX `idx_image_id` (`image_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息-图片关联表';


-- ===================================================================
-- 外键约束（可选，视项目需要决定是否启用）
-- 如使用 JPA 关联或应用层保证引用完整性，可注释掉外键以获得更好性能
-- ===================================================================
-- ALTER TABLE `images`            ADD CONSTRAINT `fk_images_uploader`        FOREIGN KEY (`uploader_id`)   REFERENCES `users` (`user_id`);
-- ALTER TABLE `contents`          ADD CONSTRAINT `fk_contents_author`        FOREIGN KEY (`author_id`)     REFERENCES `users` (`user_id`);
-- ALTER TABLE `content_images`    ADD CONSTRAINT `fk_content_images_content` FOREIGN KEY (`content_id`)    REFERENCES `contents` (`content_id`) ON DELETE CASCADE;
-- ALTER TABLE `content_images`    ADD CONSTRAINT `fk_content_images_image`   FOREIGN KEY (`image_id`)      REFERENCES `images` (`image_id`);
-- ALTER TABLE `favorites`         ADD CONSTRAINT `fk_favorites_user`         FOREIGN KEY (`user_id`)       REFERENCES `users` (`user_id`);
-- ALTER TABLE `favorites`         ADD CONSTRAINT `fk_favorites_content`      FOREIGN KEY (`content_id`)    REFERENCES `contents` (`content_id`);
-- ALTER TABLE `information_likes` ADD CONSTRAINT `fk_info_likes_user`        FOREIGN KEY (`user_id`)       REFERENCES `users` (`user_id`);
-- ALTER TABLE `information_likes` ADD CONSTRAINT `fk_info_likes_content`     FOREIGN KEY (`content_id`)    REFERENCES `contents` (`content_id`);
-- ALTER TABLE `orders`            ADD CONSTRAINT `fk_orders_demand`          FOREIGN KEY (`demand_id`)     REFERENCES `contents` (`content_id`);
-- ALTER TABLE `orders`            ADD CONSTRAINT `fk_orders_client`          FOREIGN KEY (`client_id`)     REFERENCES `users` (`user_id`);
-- ALTER TABLE `orders`            ADD CONSTRAINT `fk_orders_provider`        FOREIGN KEY (`provider_id`)   REFERENCES `users` (`user_id`);
-- ALTER TABLE `order_requests`    ADD CONSTRAINT `fk_order_req_demand`       FOREIGN KEY (`demand_id`)     REFERENCES `contents` (`content_id`);
-- ALTER TABLE `order_requests`    ADD CONSTRAINT `fk_order_req_client`       FOREIGN KEY (`client_id`)     REFERENCES `users` (`user_id`);
-- ALTER TABLE `order_requests`    ADD CONSTRAINT `fk_order_req_provider`     FOREIGN KEY (`provider_id`)   REFERENCES `users` (`user_id`);
-- ALTER TABLE `reviews`           ADD CONSTRAINT `fk_reviews_order`          FOREIGN KEY (`order_id`)      REFERENCES `orders` (`order_id`);
-- ALTER TABLE `reviews`           ADD CONSTRAINT `fk_reviews_from_user`      FOREIGN KEY (`from_user_id`)  REFERENCES `users` (`user_id`);
-- ALTER TABLE `reviews`           ADD CONSTRAINT `fk_reviews_to_user`        FOREIGN KEY (`to_user_id`)    REFERENCES `users` (`user_id`);
-- ALTER TABLE `credits`           ADD CONSTRAINT `fk_credits_user`           FOREIGN KEY (`user_id`)       REFERENCES `users` (`user_id`);
-- ALTER TABLE `credit_records`    ADD CONSTRAINT `fk_credit_records_user`    FOREIGN KEY (`user_id`)       REFERENCES `users` (`user_id`);
-- ALTER TABLE `comments`          ADD CONSTRAINT `fk_comments_author`        FOREIGN KEY (`author_id`)     REFERENCES `users` (`user_id`);
-- ALTER TABLE `comments`          ADD CONSTRAINT `fk_comments_parent`        FOREIGN KEY (`parent_comment_id`) REFERENCES `comments` (`comment_id`);
-- ALTER TABLE `comment_likes`     ADD CONSTRAINT `fk_comment_likes_comment`  FOREIGN KEY (`comment_id`)    REFERENCES `comments` (`comment_id`);
-- ALTER TABLE `comment_likes`     ADD CONSTRAINT `fk_comment_likes_user`     FOREIGN KEY (`user_id`)       REFERENCES `users` (`user_id`);
-- ALTER TABLE `disputes`          ADD CONSTRAINT `fk_disputes_order`         FOREIGN KEY (`order_id`)      REFERENCES `orders` (`order_id`);
-- ALTER TABLE `disputes`          ADD CONSTRAINT `fk_disputes_complainant`   FOREIGN KEY (`complainant_id`) REFERENCES `users` (`user_id`);
-- ALTER TABLE `disputes`          ADD CONSTRAINT `fk_disputes_respondent`    FOREIGN KEY (`respondent_id`)  REFERENCES `users` (`user_id`);
-- ALTER TABLE `dispute_votes`     ADD CONSTRAINT `fk_dispute_votes_dispute`  FOREIGN KEY (`dispute_id`)    REFERENCES `disputes` (`dispute_id`) ON DELETE CASCADE;
-- ALTER TABLE `dispute_votes`     ADD CONSTRAINT `fk_dispute_votes_voter`    FOREIGN KEY (`voter_id`)      REFERENCES `users` (`user_id`);
-- ALTER TABLE `dispute_images`    ADD CONSTRAINT `fk_dispute_images_dispute` FOREIGN KEY (`dispute_id`)    REFERENCES `disputes` (`dispute_id`) ON DELETE CASCADE;
-- ALTER TABLE `dispute_images`    ADD CONSTRAINT `fk_dispute_images_image`   FOREIGN KEY (`image_id`)      REFERENCES `images` (`image_id`);
-- ALTER TABLE `reports`           ADD CONSTRAINT `fk_reports_reporter`       FOREIGN KEY (`reporter_id`)   REFERENCES `users` (`user_id`);
-- ALTER TABLE `reports`           ADD CONSTRAINT `fk_reports_handler`        FOREIGN KEY (`handler_id`)    REFERENCES `users` (`user_id`);
-- ALTER TABLE `report_images`     ADD CONSTRAINT `fk_report_images_report`   FOREIGN KEY (`report_id`)     REFERENCES `reports` (`report_id`) ON DELETE CASCADE;
-- ALTER TABLE `report_images`     ADD CONSTRAINT `fk_report_images_image`    FOREIGN KEY (`image_id`)      REFERENCES `images` (`image_id`);


SET FOREIGN_KEY_CHECKS = 1;

-- ===================================================================
-- 脚本结束
--
-- 表清单（21 张）：
--   users             用户表
--   images            图片表
--   contents          内容表（需求+资讯）
--   content_images    内容-图片关联表
--   favorites         收藏表
--   information_likes 资讯点赞表
--   orders            订单表
--   order_requests    接单请求表
--   reviews           评价表
--   credits           信用信息表
--   credit_records    信用变动记录表
--   comments          评论表
--   comment_likes     评论点赞表
--   disputes          纠纷表
--   dispute_votes     纠纷投票表
--   dispute_images    纠纷-图片关联表
--   reports           举报表
--   report_images     举报-图片关联表
--   notifications     通知表
--   conversations     会话表
--   messages          消息表
--   message_images    消息-图片关联表
-- ===================================================================
