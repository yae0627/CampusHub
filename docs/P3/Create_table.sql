-- CampusHub MySQL 8 schema
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS users (
	user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
	student_id VARCHAR(32) NOT NULL COMMENT '学号',
	
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
	nickname VARCHAR(64) NOT NULL COMMENT '昵称',
	campus ENUM('GULOU', 'PUKOU', 'XIANLIN', 'SUZHOU') NOT NULL COMMENT '校区',
	email VARCHAR(128) NULL COMMENT '邮箱',
	avatar_url VARCHAR(500) NULL COMMENT '头像URL',
	identity ENUM('REGULAR', 'HIGH_CREDIT', 'ADMIN') NOT NULL DEFAULT 'REGULAR' COMMENT '身份',
	status ENUM('NORMAL', 'BANNED', 'LOCKED', 'DEACTIVATED') NOT NULL DEFAULT 'NORMAL' COMMENT '用户状态',
	
    registration_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
	last_login_date DATETIME NULL COMMENT '最后登录时间',
	updated_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
	
    PRIMARY KEY (user_id),
	UNIQUE KEY uk_users_student_id (student_id),
	KEY idx_users_status_identity (status, identity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS credits (
	user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
	
    credit_score DECIMAL(10,2) NOT NULL DEFAULT 100.00 COMMENT '信用分',
	level ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL DEFAULT 'HIGH' COMMENT '信用等级',
	violation_count INT NOT NULL DEFAULT 0 COMMENT '违规次数',
	
    updated_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
	
    PRIMARY KEY (user_id),
	CONSTRAINT fk_credits_user
		FOREIGN KEY (user_id) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='信用账户表';

CREATE TABLE IF NOT EXISTS credit_records (
	record_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
	user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
	
    delta DECIMAL(10,2) NOT NULL COMMENT '信用变动值(正负)',
	reason VARCHAR(64) NOT NULL COMMENT '变动原因',
	related_type ENUM('ORDER', 'REVIEW', 'DISPUTE', 'REPORT', 'OTHER') NOT NULL DEFAULT 'OTHER' COMMENT '关联业务类型',
	related_id BIGINT UNSIGNED NULL COMMENT '关联业务ID',
	
    created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	
    PRIMARY KEY (record_id),
	KEY idx_credit_records_user_created (user_id, created_date),
	KEY idx_credit_records_related (related_type, related_id),
	CONSTRAINT fk_credit_records_user
		FOREIGN KEY (user_id) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='信用变动记录表';

CREATE TABLE IF NOT EXISTS contents (
	content_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '内容ID',
	content_type ENUM('DEMAND', 'INFORMATION') NOT NULL COMMENT '内容类型',
	
    author_id BIGINT UNSIGNED NOT NULL COMMENT '作者ID',
	title VARCHAR(200) NOT NULL COMMENT '标题',
	description TEXT NOT NULL COMMENT '描述',
	tags JSON NULL COMMENT '标签(JSON数组)',
	
    campus ENUM('GULOU', 'PUKOU', 'XIANLIN', 'SUZHOU') NULL COMMENT '需求校区',
	location VARCHAR(255) NULL COMMENT '需求地点',
	reward DECIMAL(10,2) NULL COMMENT '需求报酬',
	deadline DATETIME NULL COMMENT '需求截止时间',
	is_need_agree TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否需同意接单',
	demand_status ENUM('OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELED', 'EXPIRED') NULL COMMENT '需求状态',
	
    like_count BIGINT NOT NULL DEFAULT 0 COMMENT '点赞量(资讯)',
	comment_count BIGINT NOT NULL DEFAULT 0 COMMENT '评论量(资讯)',
	
    view_count BIGINT NOT NULL DEFAULT 0 COMMENT '浏览量',
	favorite_count BIGINT NOT NULL DEFAULT 0 COMMENT '收藏量',
    status ENUM('DRAFT', 'PUBLISHED', 'DELETED') NOT NULL DEFAULT 'DRAFT' COMMENT '内容状态',
	
    created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	updated_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
	
    PRIMARY KEY (content_id),
	KEY idx_contents_author (author_id),
	KEY idx_contents_type_status (content_type, status),
	KEY idx_contents_demand_filters (campus, demand_status, deadline),
	CONSTRAINT fk_contents_author
		FOREIGN KEY (author_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容表(需求+资讯)';

CREATE TABLE IF NOT EXISTS favorites (
	favorite_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
	user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
	content_id BIGINT UNSIGNED NOT NULL COMMENT '内容ID',
	content_type ENUM('DEMAND', 'INFORMATION') NOT NULL COMMENT '内容类型',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
	
    PRIMARY KEY (favorite_id),
	UNIQUE KEY uk_favorites_user_content (user_id, content_id),
	KEY idx_favorites_user_created (user_id, created_date),
	CONSTRAINT fk_favorites_user
		FOREIGN KEY (user_id) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_favorites_content
		FOREIGN KEY (content_id) REFERENCES contents(content_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表';

CREATE TABLE IF NOT EXISTS information_likes (
	like_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '点赞ID',
	user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
	content_id BIGINT UNSIGNED NOT NULL COMMENT '资讯内容ID',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
	
    PRIMARY KEY (like_id),
	UNIQUE KEY uk_information_likes_user_content (user_id, content_id),
	KEY idx_information_likes_content (content_id),
	CONSTRAINT fk_information_likes_user
		FOREIGN KEY (user_id) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_information_likes_content
		FOREIGN KEY (content_id) REFERENCES contents(content_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资讯点赞表';

CREATE TABLE IF NOT EXISTS comments (
	comment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评论ID',
	target_type ENUM('CONTENT', 'DISPUTE') NOT NULL COMMENT '评论目标类型',
	target_id BIGINT UNSIGNED NOT NULL COMMENT '评论目标ID',
	
    author_id BIGINT UNSIGNED NOT NULL COMMENT '作者ID',
	parent_comment_id BIGINT UNSIGNED NULL COMMENT '父评论ID',
	text TEXT NOT NULL COMMENT '评论内容',
	like_count BIGINT NOT NULL DEFAULT 0 COMMENT '点赞数',
	status ENUM('ACTIVE', 'DELETED') NOT NULL DEFAULT 'ACTIVE' COMMENT '评论状态',
	
    created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	updated_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
	
    PRIMARY KEY (comment_id),
	KEY idx_comments_target (target_type, target_id, created_date),
	KEY idx_comments_author (author_id, created_date),
	KEY idx_comments_parent (parent_comment_id),
	CONSTRAINT fk_comments_author
		FOREIGN KEY (author_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_comments_parent
		FOREIGN KEY (parent_comment_id) REFERENCES comments(comment_id)
		ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表';

CREATE TABLE IF NOT EXISTS comment_likes (
	like_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '点赞ID',
	comment_id BIGINT UNSIGNED NOT NULL COMMENT '评论ID',
	user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
	
    PRIMARY KEY (like_id),
	UNIQUE KEY uk_comment_likes_comment_user (comment_id, user_id),
	KEY idx_comment_likes_user (user_id),
	CONSTRAINT fk_comment_likes_comment
		FOREIGN KEY (comment_id) REFERENCES comments(comment_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_comment_likes_user
		FOREIGN KEY (user_id) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论点赞表';

CREATE TABLE IF NOT EXISTS order_requests (
	request_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '接单请求ID',
	demand_id BIGINT UNSIGNED NOT NULL COMMENT '需求ID',
	client_id BIGINT UNSIGNED NOT NULL COMMENT '需求方ID',
	provider_id BIGINT UNSIGNED NOT NULL COMMENT '协助方ID',
	request_message VARCHAR(500) NULL COMMENT '请求留言',
	status ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELED') NOT NULL DEFAULT 'PENDING' COMMENT '请求状态',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	acted_date DATETIME NULL COMMENT '处理时间',
	
    PRIMARY KEY (request_id),
	KEY idx_order_requests_demand_status (demand_id, status),
	KEY idx_order_requests_provider_status (provider_id, status),
	KEY idx_order_requests_client_status (client_id, status),
	CONSTRAINT fk_order_requests_demand
		FOREIGN KEY (demand_id) REFERENCES contents(content_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_order_requests_client
		FOREIGN KEY (client_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_order_requests_provider
		FOREIGN KEY (provider_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接单请求表';

CREATE TABLE IF NOT EXISTS orders (
	order_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
	demand_id BIGINT UNSIGNED NOT NULL COMMENT '需求ID',
	client_id BIGINT UNSIGNED NOT NULL COMMENT '需求方ID',
	provider_id BIGINT UNSIGNED NOT NULL COMMENT '协助方ID',
	complete_flag TINYINT(1) NOT NULL DEFAULT 0 COMMENT '双方完成标记（00-未完成，01-需求方已完成，10-协助方已完成，11-双方已完成）',
	cancel_flag TINYINT(1) NOT NULL DEFAULT 0 COMMENT '双方取消标记（00-未取消，01-需求方已取消，10-协助方已取消，11-双方已取消）',
	reward DECIMAL(10,2) NOT NULL COMMENT '订单报酬',
	status ENUM('CREATED', 'IN_PROGRESS', 'COMPLETED', 'CANCELED') NOT NULL DEFAULT 'CREATED' COMMENT '订单状态',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	accepted_date DATETIME NULL COMMENT '接单时间',
	completed_date DATETIME NULL COMMENT '完成时间',
	pending_review_date DATETIME NULL COMMENT '进入待评价状态的时间',
	canceled_date DATETIME NULL COMMENT '取消时间',
	
    PRIMARY KEY (order_id),
	KEY idx_orders_demand (demand_id),
	KEY idx_orders_client_status (client_id, status, created_date),
	KEY idx_orders_provider_status (provider_id, status, created_date),
	CONSTRAINT fk_orders_demand
		FOREIGN KEY (demand_id) REFERENCES contents(content_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_orders_client
		FOREIGN KEY (client_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_orders_provider
		FOREIGN KEY (provider_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';

CREATE TABLE IF NOT EXISTS reviews (
	review_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评价ID',
	order_id BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
	from_user_id BIGINT UNSIGNED NOT NULL COMMENT '评价者ID',
	to_user_id BIGINT UNSIGNED NOT NULL COMMENT '被评价者ID',
	rating TINYINT UNSIGNED NOT NULL COMMENT '评分(1-5)',
	comment TEXT NULL COMMENT '评价内容',
	status ENUM('ACTIVE', 'DELETED') NOT NULL DEFAULT 'ACTIVE' COMMENT '评价状态',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	updated_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
	
    PRIMARY KEY (review_id),
	UNIQUE KEY uk_reviews_order_from_user (order_id, from_user_id),
	KEY idx_reviews_to_user_created (to_user_id, created_date),
	CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5),
	CONSTRAINT fk_reviews_order
		FOREIGN KEY (order_id) REFERENCES orders(order_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_reviews_from_user
		FOREIGN KEY (from_user_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_reviews_to_user
		FOREIGN KEY (to_user_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评价表';

CREATE TABLE IF NOT EXISTS disputes (
	dispute_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '纠纷ID',
	order_id BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
	complainant_id BIGINT UNSIGNED NOT NULL COMMENT '投诉方ID',
	respondent_id BIGINT UNSIGNED NOT NULL COMMENT '被投诉方ID',
	supporting_count INT NOT NULL DEFAULT 0 COMMENT '支持票数',
	opposing_count INT NOT NULL DEFAULT 0 COMMENT '反对票数',
	reason TEXT NOT NULL COMMENT '投诉原因',
	resolution TEXT NULL COMMENT '裁定说明',
	status ENUM('OPEN', 'PROCESSING', 'RESOLVED', 'REJECTED') NOT NULL DEFAULT 'OPEN' COMMENT '纠纷状态',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	resolved_date DATETIME NULL COMMENT '裁定时间',
	
    PRIMARY KEY (dispute_id),
	UNIQUE KEY uk_disputes_order (order_id),
	KEY idx_disputes_status_created (status, created_date),
	KEY idx_disputes_complainant (complainant_id),
	KEY idx_disputes_respondent (respondent_id),
	CONSTRAINT fk_disputes_order
		FOREIGN KEY (order_id) REFERENCES orders(order_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_disputes_complainant
		FOREIGN KEY (complainant_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_disputes_respondent
		FOREIGN KEY (respondent_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='纠纷表';

CREATE TABLE IF NOT EXISTS dispute_votes (
	vote_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '投票ID',
	dispute_id BIGINT UNSIGNED NOT NULL COMMENT '纠纷ID',
	voter_id BIGINT UNSIGNED NOT NULL COMMENT '投票人ID',
	vote_type ENUM('SUPPORT', 'OPPOSE') NOT NULL COMMENT '投票类型',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投票时间',
	
    PRIMARY KEY (vote_id),
	UNIQUE KEY uk_dispute_votes_dispute_voter (dispute_id, voter_id),
	KEY idx_dispute_votes_voter (voter_id, created_date),
	CONSTRAINT fk_dispute_votes_dispute
		FOREIGN KEY (dispute_id) REFERENCES disputes(dispute_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_dispute_votes_voter
		FOREIGN KEY (voter_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='纠纷投票表';

CREATE TABLE IF NOT EXISTS reports (
	report_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '举报ID',
	reporter_user_id BIGINT UNSIGNED NOT NULL COMMENT '举报人ID',
	reported_user_id BIGINT UNSIGNED NOT NULL COMMENT '被举报人ID',
	target_type ENUM('CONTENT', 'COMMENT', 'DISPUTE') NOT NULL COMMENT '举报目标类型',
	target_id BIGINT UNSIGNED NOT NULL COMMENT '举报目标ID',
	reason TEXT NOT NULL COMMENT '举报原因',
	resolution TEXT NULL COMMENT '裁定说明',
	status ENUM('OPEN', 'RESOLVED', 'REJECTED') NOT NULL DEFAULT 'OPEN' COMMENT '举报状态',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	resolved_date DATETIME NULL COMMENT '裁定时间',
	
    PRIMARY KEY (report_id),
	KEY idx_reports_status_created (status, created_date),
	KEY idx_reports_reporter (reporter_user_id),
	KEY idx_reports_reported (reported_user_id),
	KEY idx_reports_target (target_type, target_id),
	CONSTRAINT fk_reports_reporter
		FOREIGN KEY (reporter_user_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_reports_reported
		FOREIGN KEY (reported_user_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='举报表';

CREATE TABLE IF NOT EXISTS conversations (
	conversation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID',
	user_id1 BIGINT UNSIGNED NOT NULL COMMENT '用户1',
	user_id2 BIGINT UNSIGNED NOT NULL COMMENT '用户2',
	last_message_id BIGINT UNSIGNED NULL COMMENT '最后消息ID',
	last_message_date DATETIME NULL COMMENT '最后消息时间',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	
    PRIMARY KEY (conversation_id),
	UNIQUE KEY uk_conversations_pair (user_id1, user_id2),
	KEY idx_conversations_last_message_date (last_message_date),
	CONSTRAINT chk_conversations_user_order CHECK (user_id1 < user_id2),
	CONSTRAINT fk_conversations_user1
		FOREIGN KEY (user_id1) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_conversations_user2
		FOREIGN KEY (user_id2) REFERENCES users(user_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会话表';

CREATE TABLE IF NOT EXISTS messages (
	message_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
	conversation_id BIGINT UNSIGNED NOT NULL COMMENT '会话ID',
	sender_id BIGINT UNSIGNED NOT NULL COMMENT '发送者ID',
	receiver_id BIGINT UNSIGNED NOT NULL COMMENT '接收者ID',
	referenced_type ENUM('ORDER', 'REVIEW', 'DISPUTE', 'REPORT', 'SYSTEM', 'NONE') NOT NULL DEFAULT 'NONE' COMMENT '关联业务类型',
	referenced_id BIGINT UNSIGNED NULL COMMENT '关联业务ID',
	message_type ENUM('TEXT', 'ORDER_NOTIFICATION', 'REVIEW_NOTIFICATION', 'DISPUTE_NOTIFICATION', 'SYSTEM_NOTIFICATION') NOT NULL COMMENT '消息类型',
	content TEXT NOT NULL COMMENT '消息内容',
	status ENUM('UNREAD', 'READ', 'RECALLED') NOT NULL DEFAULT 'UNREAD' COMMENT '消息状态',
	deleted_by_sender TINYINT(1) NOT NULL DEFAULT 0 COMMENT '发送者是否删除(仅自己可见)',
	deleted_by_receiver TINYINT(1) NOT NULL DEFAULT 0 COMMENT '接收者是否删除(仅自己可见)',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	read_date DATETIME NULL COMMENT '已读时间',
	recalled_date DATETIME NULL COMMENT '撤回时间',
	
    PRIMARY KEY (message_id),
	KEY idx_messages_conversation_created (conversation_id, created_date),
	KEY idx_messages_receiver_status (receiver_id, status, created_date),
	KEY idx_messages_sender_created (sender_id, created_date),
	CONSTRAINT fk_messages_conversation
		FOREIGN KEY (conversation_id) REFERENCES conversations(conversation_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_messages_sender
		FOREIGN KEY (sender_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE,
	CONSTRAINT fk_messages_receiver
		FOREIGN KEY (receiver_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息表';

CREATE TABLE IF NOT EXISTS images (
	image_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '图片ID',
	uploader_id BIGINT UNSIGNED NOT NULL COMMENT '上传者ID',
	url VARCHAR(500) NOT NULL COMMENT '图片URL',
	name VARCHAR(255) NOT NULL COMMENT '图片文件名',
	size BIGINT UNSIGNED NOT NULL COMMENT '图片文件大小(字节)',
	mime_type VARCHAR(64) NOT NULL COMMENT '文件类型(如image/jpeg)',
	description VARCHAR(500) NULL COMMENT '图片描述',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
	
    PRIMARY KEY (image_id),
	KEY idx_images_uploader_created (uploader_id, created_date),
	CONSTRAINT fk_images_uploader
		FOREIGN KEY (uploader_id) REFERENCES users(user_id)
		ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='图片表';

CREATE TABLE IF NOT EXISTS content_images (
	relation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
	content_id BIGINT UNSIGNED NOT NULL COMMENT '内容ID',
	image_id BIGINT UNSIGNED NOT NULL COMMENT '图片ID',
	display_order TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '显示顺序',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
	
    PRIMARY KEY (relation_id),
	UNIQUE KEY uk_content_images_content_image (content_id, image_id),
	KEY idx_content_images_image (image_id),
	CONSTRAINT fk_content_images_content
		FOREIGN KEY (content_id) REFERENCES contents(content_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_content_images_image
		FOREIGN KEY (image_id) REFERENCES images(image_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容图片关联表';

CREATE TABLE IF NOT EXISTS dispute_images (
	relation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
	dispute_id BIGINT UNSIGNED NOT NULL COMMENT '纠纷ID',
	image_id BIGINT UNSIGNED NOT NULL COMMENT '图片ID',
	display_order TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '显示顺序',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
	
    PRIMARY KEY (relation_id),
	UNIQUE KEY uk_dispute_images_dispute_image (dispute_id, image_id),
	KEY idx_dispute_images_image (image_id),
	CONSTRAINT fk_dispute_images_dispute
		FOREIGN KEY (dispute_id) REFERENCES disputes(dispute_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_dispute_images_image
		FOREIGN KEY (image_id) REFERENCES images(image_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='纠纷图片关联表';

CREATE TABLE IF NOT EXISTS report_images (
	relation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
	report_id BIGINT UNSIGNED NOT NULL COMMENT '举报ID',
	image_id BIGINT UNSIGNED NOT NULL COMMENT '图片ID',
	display_order TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '显示顺序',
	created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
	
    PRIMARY KEY (relation_id),
	UNIQUE KEY uk_report_images_report_image (report_id, image_id),
	KEY idx_report_images_image (image_id),
	CONSTRAINT fk_report_images_report
		FOREIGN KEY (report_id) REFERENCES reports(report_id)
		ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT fk_report_images_image
		FOREIGN KEY (image_id) REFERENCES images(image_id)
		ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='举报图片关联表';

ALTER TABLE conversations
	ADD CONSTRAINT fk_conversations_last_message
	FOREIGN KEY (last_message_id) REFERENCES messages(message_id)
	ON DELETE SET NULL ON UPDATE CASCADE;

SET FOREIGN_KEY_CHECKS = 1;
