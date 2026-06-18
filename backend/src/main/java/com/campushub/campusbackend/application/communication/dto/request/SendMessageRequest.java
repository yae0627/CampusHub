package com.campushub.campusbackend.application.communication.dto.request;

import java.util.List;

/**
 * 发送消息请求。
 */
public class SendMessageRequest {

    private Long participantId;
    private String content;
    private String type;
    private List<Long> imageIds;

    public Long getParticipantId() {
        return participantId;
    }

    public void setParticipantId(Long participantId) {
        this.participantId = participantId;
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

    public List<Long> getImageIds() {
        return imageIds;
    }

    public void setImageIds(List<Long> imageIds) {
        this.imageIds = imageIds;
    }
}
