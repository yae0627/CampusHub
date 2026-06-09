package com.campushub.campusbackend.domain.communication.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 会话领域实体，表示两个用户之间的私聊会话。
 */
public class Conversation {
    private Long conversationId;
    private Long userId1;
    private Long userId2;
    private Long lastMessageId;
    private LocalDateTime lastMessageTime;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;

    public Conversation() {
        this.createdDate = LocalDateTime.now();
        this.updatedDate = LocalDateTime.now();
    }

    /**
     * 创建两个用户之间的会话。
     * userId1 和 userId2 会按大小排序以保证唯一性。
     */
    public static Conversation create(Long userA, Long userB) {
        Conversation conversation = new Conversation();
        if (userA.compareTo(userB) <= 0) {
            conversation.setUserId1(userA);
            conversation.setUserId2(userB);
        } else {
            conversation.setUserId1(userB);
            conversation.setUserId2(userA);
        }
        return conversation;
    }

    /** 判断指定用户是否参与此会话。 */
    public boolean hasParticipant(Long userId) {
        return userId != null && (userId.equals(userId1) || userId.equals(userId2));
    }

    /** 获取对方的用户 ID。 */
    public Long getOtherParticipantId(Long currentUserId) {
        if (currentUserId == null) return null;
        if (currentUserId.equals(userId1)) return userId2;
        if (currentUserId.equals(userId2)) return userId1;
        return null;
    }

    // ===== getters / setters =====

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public Long getUserId1() {
        return userId1;
    }

    public void setUserId1(Long userId1) {
        this.userId1 = Objects.requireNonNull(userId1, "userId1 cannot be null");
    }

    public Long getUserId2() {
        return userId2;
    }

    public void setUserId2(Long userId2) {
        this.userId2 = Objects.requireNonNull(userId2, "userId2 cannot be null");
    }

    public Long getLastMessageId() {
        return lastMessageId;
    }

    public void setLastMessageId(Long lastMessageId) {
        this.lastMessageId = lastMessageId;
    }

    public LocalDateTime getLastMessageTime() {
        return lastMessageTime;
    }

    public void setLastMessageTime(LocalDateTime lastMessageTime) {
        this.lastMessageTime = lastMessageTime;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
    }
}
