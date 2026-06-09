package com.campushub.campusbackend.domain.user.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 管理员处罚用户事件（封禁或限制）。
 * <p>
 * 当管理员将用户状态设为 BANNED 或 LOCKED 时发布，
 * 触发信用分重置为 30 分。
 */
public class AdminPunishUserEvent extends DomainEvent {

    private final Long userId;
    private final Long adminId;

    public AdminPunishUserEvent(Long userId, Long adminId) {
        super();
        this.userId = userId;
        this.adminId = adminId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getAdminId() {
        return adminId;
    }
}
