package com.campushub.campusbackend.domain.communication.repository;

import java.util.List;
import java.util.Optional;

import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;

/**
 * 通知仓储接口。
 */
public interface NotificationRepository {

    Optional<Notification> findById(Long notificationId);

    /**
     * 分页查询指定接收者的通知列表（按创建时间倒序）。
     *
     * @param recipientId 接收者 ID
     * @param type        通知类型筛选（可选）
     * @param isRead      已读状态筛选（可选）
     * @param page        页码（从 1 开始）
     * @param pageSize    每页条数
     * @return 通知列表
     */
    List<Notification> findByRecipientId(Long recipientId, MessageType type, Boolean isRead,
                                          int page, int pageSize);

    /** 统计接收者的通知总数。 */
    long countByRecipientId(Long recipientId);

    void save(Notification notification);

    /** 标记单条通知已读。 */
    int markAsRead(Long notificationId, Long recipientId);

    /** 标记接收者的所有通知已读。 */
    int markAllAsRead(Long recipientId);

    /** 统计接收者的未读通知数量。 */
    int countUnreadByRecipientId(Long recipientId);

    boolean existsById(Long notificationId);
}
