package com.campushub.campusbackend.domain.communication.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.campushub.campusbackend.domain.communication.enums.MessageType;

/**
 * 消息领域实体。
 */
public class Message {
    private Long messageId;
    private Long conversationId;
    private Long senderId;
    private Long receiverId;
    private String content;
    private MessageType type;
    private boolean isRead;
    private boolean isRecalled;
    private boolean isDeletedBySender;
    private boolean isDeletedByReceiver;
    private LocalDateTime sendTime;
    private LocalDateTime createdDate;
    private List<Long> imageIds = new ArrayList<>();

    public Message() {
        this.type = MessageType.TEXT;
        this.isRead = false;
        this.isRecalled = false;
        this.isDeletedBySender = false;
        this.isDeletedByReceiver = false;
        this.sendTime = LocalDateTime.now();
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 创建一条文本消息。
     */
    public static Message create(Long conversationId, Long senderId, Long receiverId, String content) {
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setType(MessageType.TEXT);
        return message;
    }

    /** 标记为已读。 */
    public void markAsRead() {
        this.isRead = true;
    }

    /** 撤回消息。 */
    public void recall() {
        this.isRecalled = true;
    }

    /** 发送者删除（软删除，仅对自己隐藏）。 */
    public void deleteBySender() {
        this.isDeletedBySender = true;
    }

    /** 接收者删除（软删除，仅对自己隐藏）。 */
    public void deleteByReceiver() {
        this.isDeletedByReceiver = true;
    }

    /** 消息是否对指定用户可见。 */
    public boolean isVisibleTo(Long userId) {
        if (userId == null) return false;
        if (userId.equals(senderId)) return !isDeletedBySender;
        if (userId.equals(receiverId)) return !isDeletedByReceiver;
        return false;
    }

    // ===== getters / setters =====

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = Objects.requireNonNull(conversationId, "conversationId cannot be null");
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = Objects.requireNonNull(senderId, "senderId cannot be null");
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = Objects.requireNonNull(receiverId, "receiverId cannot be null");
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        if ((content == null || content.isBlank()) && (imageIds == null || imageIds.isEmpty())) {
            throw new IllegalArgumentException("content cannot be blank");
        }
        this.content = content == null ? "" : content;
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type == null ? MessageType.TEXT : type;
    }

    public boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(boolean isRead) {
        this.isRead = isRead;
    }

    public boolean getIsRecalled() {
        return isRecalled;
    }

    public void setIsRecalled(boolean isRecalled) {
        this.isRecalled = isRecalled;
    }

    public boolean getIsDeletedBySender() {
        return isDeletedBySender;
    }

    public void setIsDeletedBySender(boolean isDeletedBySender) {
        this.isDeletedBySender = isDeletedBySender;
    }

    public boolean getIsDeletedByReceiver() {
        return isDeletedByReceiver;
    }

    public void setIsDeletedByReceiver(boolean isDeletedByReceiver) {
        this.isDeletedByReceiver = isDeletedByReceiver;
    }

    public LocalDateTime getSendTime() {
        return sendTime;
    }

    public void setSendTime(LocalDateTime sendTime) {
        this.sendTime = sendTime == null ? LocalDateTime.now() : sendTime;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public List<Long> getImageIds() {
        return imageIds;
    }

    public void setImageIds(List<Long> imageIds) {
        this.imageIds = imageIds == null ? new ArrayList<>() : new ArrayList<>(imageIds);
    }
}
