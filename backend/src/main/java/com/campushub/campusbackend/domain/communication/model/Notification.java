package com.campushub.campusbackend.domain.communication.model;

import java.time.LocalDateTime;
import java.util.Objects;

import com.campushub.campusbackend.domain.communication.enums.MessageType;

/**
 * 通知领域实体。
 */
public class Notification {
    private Long notificationId;
    private Long recipientId;
    private MessageType type;
    private String title;
    private String content;
    private boolean isRead;
    private Long relatedId;
    private LocalDateTime createdDate;

    public Notification() {
        this.isRead = false;
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 创建一条系统通知。
     */
    public static Notification create(Long recipientId, MessageType type, String title,
                                       String content, Long relatedId) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRelatedId(relatedId);
        return notification;
    }

    /** 标记为已读。 */
    public void markAsRead() {
        this.isRead = true;
    }

    // ===== getters / setters =====

    public Long getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(Long notificationId) {
        this.notificationId = notificationId;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Long recipientId) {
        this.recipientId = Objects.requireNonNull(recipientId, "recipientId cannot be null");
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = Objects.requireNonNull(type, "type cannot be null");
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title cannot be blank");
        }
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content cannot be blank");
        }
        this.content = content;
    }

    public boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(boolean isRead) {
        this.isRead = isRead;
    }

    public Long getRelatedId() {
        return relatedId;
    }

    public void setRelatedId(Long relatedId) {
        this.relatedId = relatedId;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }
}
