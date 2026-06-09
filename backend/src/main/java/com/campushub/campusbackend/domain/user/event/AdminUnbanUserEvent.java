package com.campushub.campusbackend.domain.user.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 管理员解除用户封禁事件。
 * <p>
 * 当管理员将用户状态从 BANNED 恢复为 NORMAL 时发布，
 * 触发信用分重置为 70 分。
 */
public class AdminUnbanUserEvent extends DomainEvent {

    private final Long userId;
    private final Long adminId;

    public AdminUnbanUserEvent(Long userId, Long adminId) {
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
