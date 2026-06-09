package com.campushub.campusbackend.application.communication.dto.request;

/**
 * 发送消息请求。
 */
public class SendMessageRequest {

    private Long participantId;
    private String content;
    private String type;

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
}
