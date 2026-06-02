package com.campushub.campusbackend.infrastructure.persistence.conversation.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

import com.campushub.campusbackend.domain.communication.enums.MessageType;

/**
 * 消息表 JPA 实体映射。
 */
@Entity
@Table(name = "messages")
public class MessageJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Long messageId;

    @Column(name = "conversation_id", nullable = false)
    private Long conversationId;

    @Column(name = "sender_id", nullable = false)
    private Long senderId;

    @Column(name = "receiver_id", nullable = false)
    private Long receiverId;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 50)
    private MessageType type;

    @Column(name = "is_read", nullable = false)
    private boolean isRead;

    @Column(name = "is_recalled", nullable = false)
    private boolean isRecalled;

    @Column(name = "is_deleted_by_sender", nullable = false)
    private boolean isDeletedBySender;

    @Column(name = "is_deleted_by_receiver", nullable = false)
    private boolean isDeletedByReceiver;

    @Column(name = "send_time", nullable = false)
    private LocalDateTime sendTime;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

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
        this.conversationId = conversationId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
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
        this.sendTime = sendTime;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
}
