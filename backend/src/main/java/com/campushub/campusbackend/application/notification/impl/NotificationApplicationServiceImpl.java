package com.campushub.campusbackend.application.notification.impl;

import com.campushub.campusbackend.application.notification.dto.response.NotificationResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.application.notification.service.NotificationApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;
import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 通知查询应用服务实现。
 */
@Service
public class NotificationApplicationServiceImpl implements NotificationApplicationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationApplicationServiceImpl.class);
    private static final int DEFAULT_PAGE_SIZE = 50;

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationApplicationServiceImpl(NotificationRepository notificationRepository,
                                               SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public List<NotificationResponse> getNotifications(Long currentUserId, String type, Boolean isRead) {
        MessageType messageType = parseType(type);
        List<Notification> notifications = notificationRepository.findByRecipientId(
            currentUserId, messageType, isRead, 1, DEFAULT_PAGE_SIZE);

        List<NotificationResponse> responses = new ArrayList<>();
        for (Notification notification : notifications) {
            responses.add(toResponse(notification));
        }
        return responses;
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId, Long currentUserId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND);
        }
        int updated = notificationRepository.markAsRead(notificationId, currentUserId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOTIFICATION_ACCESS_DENIED);
        }
        logger.info("通知已标记已读: notificationId={}, userId={}", notificationId, currentUserId);

        pushUnreadCount(currentUserId);
    }

    @Override
    @Transactional
    public void markAllAsRead(Long currentUserId) {
        int count = notificationRepository.markAllAsRead(currentUserId);
        logger.info("全部通知已标记已读: userId={}, count={}", currentUserId, count);

        pushUnreadCount(currentUserId);
    }

    /** 推送最新未读数到 WebSocket。 */
    private void pushUnreadCount(Long userId) {
        try {
            int unreadCount = notificationRepository.countUnreadByRecipientId(userId);
            messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/unread-count",
                new UnreadCountResponse(unreadCount));
        } catch (Exception e) {
            logger.warn("WebSocket 未读数推送失败: userId={}", userId, e);
        }
    }

    @Override
    public UnreadCountResponse getUnreadCount(Long currentUserId) {
        int count = notificationRepository.countUnreadByRecipientId(currentUserId);
        return new UnreadCountResponse(count);
    }

    private NotificationResponse toResponse(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setNotificationId(notification.getNotificationId());
        response.setType(notification.getType().name());
        response.setTitle(notification.getTitle());
        response.setContent(notification.getContent());
        response.setIsRead(notification.getIsRead());
        response.setRelatedId(notification.getRelatedId());
        response.setCreatedDate(notification.getCreatedDate());
        return response;
    }

    private MessageType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return MessageType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
