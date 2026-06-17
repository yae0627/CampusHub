package com.campushub.campusbackend.application.notification.service;

import com.campushub.campusbackend.application.notification.dto.response.NotificationResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import java.util.List;

/**
 * 通知查询应用服务接口。
 * 处理前端发起的通知查询与操作请求。
 */
public interface NotificationApplicationService {

    /**
     * 获取当前用户的通知列表。
     *
     * @param currentUserId 当前用户 ID
     * @param type          通知类型筛选（可选），对应 MessageType 枚举值
     * @param isRead        已读状态筛选（可选）
     * @return 通知列表
     */
    List<NotificationResponse> getNotifications(Long currentUserId, String type, Boolean isRead);

    /**
     * 标记单条通知已读。
     *
     * @param notificationId 通知 ID
     * @param currentUserId  当前用户 ID
     */
    void markAsRead(Long notificationId, Long currentUserId);

    /**
     * 标记当前用户所有通知已读。
     *
     * @param currentUserId 当前用户 ID
     */
    void markAllAsRead(Long currentUserId);

    /**
     * 获取当前用户未读通知数量。
     *
     * @param currentUserId 当前用户 ID
     * @return 未读数量
     */
    UnreadCountResponse getUnreadCount(Long currentUserId);
}
