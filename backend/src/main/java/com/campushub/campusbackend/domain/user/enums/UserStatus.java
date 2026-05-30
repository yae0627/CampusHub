package com.campushub.campusbackend.domain.user.enums;

/**
 * 用户账户状态枚举。
 */
public enum UserStatus {
	/** 正常状态，可使用全部功能。 */
	NORMAL,
	/** 封禁状态，禁止登录。 */
	BANNED,
	/** 限制状态，可登录但受限。 */
	LOCKED,
	/** 注销状态，账户失效。 */
	DEACTIVATED
}
