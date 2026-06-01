package com.campushub.campusbackend.application.notification.dto.response;

/**
 * 未读通知数量响应。
 */
public class UnreadCountResponse {

    private int unreadCount;

    public UnreadCountResponse() {
    }

    public UnreadCountResponse(int unreadCount) {
        this.unreadCount = unreadCount;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }
}
