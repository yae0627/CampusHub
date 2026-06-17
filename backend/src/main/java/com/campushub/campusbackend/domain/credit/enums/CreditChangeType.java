package com.campushub.campusbackend.domain.credit.enums;

/**
 * 信用分变动原因枚举。
 */
public enum CreditChangeType {

    // ==================== 评价相关（Review Domain） ====================

	/** 评价评分 */
	REVIEW_RATING,

	/** 评价过期自动截止 */
	REVIEW_EXPIRED,

    // ==================== 纠纷相关（Dispute Domain） ====================

    /** 纠纷裁定被执行 */
    DISPUTE_ADJUDICATE_EXECUTED,

    // ==================== 举报相关（Report Domain） ====================

    /** 举报成立 */
    REPORT_ADJUDICATE_EXECUTED,

    /** 举报驳回 */
    REPORT_ADJUDICATE_REJECTED,


    // ==================== 系统行为相关（System Behavior） ====================

    /** 管理员解除封禁/限制时重置信用分 */
    ADMIN_UNBAN_CREDIT_RESET,

    /** 管理员封禁/限制时重置信用分 */
    ADMIN_PUNISH_CREDIT_RESET,
}
