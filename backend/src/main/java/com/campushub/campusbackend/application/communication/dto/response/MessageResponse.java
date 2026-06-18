package com.campushub.campusbackend.application.communication.dto.response;

import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息响应。
 */
public class MessageResponse {

    private Long messageId;
    private Long senderId;
    private String senderName;
    private String senderAvatar;
    private String content;
    private String type;
    private boolean isRead;
    private LocalDateTime sendTime;
    private boolean isRecalled;
    private Long conversationId;
    private List<ImageItemResponse> images;

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderAvatar() {
        return senderAvatar;
    }

    public void setSenderAvatar(String senderAvatar) {
        this.senderAvatar = senderAvatar;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(boolean isRead) {
        this.isRead = isRead;
    }

    public LocalDateTime getSendTime() {
        return sendTime;
    }

    public void setSendTime(LocalDateTime sendTime) {
        this.sendTime = sendTime;
    }

    public boolean getIsRecalled() {
        return isRecalled;
    }

    public void setIsRecalled(boolean isRecalled) {
        this.isRecalled = isRecalled;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public List<ImageItemResponse> getImages() {
        return images;
    }

    public void setImages(List<ImageItemResponse> images) {
        this.images = images;
    }
}
