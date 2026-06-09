package com.campushub.campusbackend.domain.user.enums;

/**
 * 用户身份类型枚举。
 */
public enum Identity {
	/** 低级用户。对应信用等级 LOW */
	POOR,
	/** 普通用户。对应信用等级 MEDIUM */
	NORMAL,
	/** 高级用户。对应信用等级 HIGH */
	PREMIUM,
	/** 管理员。 */
	ADMIN
}
