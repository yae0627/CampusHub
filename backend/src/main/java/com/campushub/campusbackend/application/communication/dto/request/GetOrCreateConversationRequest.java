package com.campushub.campusbackend.application.communication.dto.request;

/**
 * 获取或创建会话请求。
 */
public class GetOrCreateConversationRequest {
    private Long participantId;

    public Long getParticipantId() {
        return participantId;
    }

    public void setParticipantId(Long participantId) {
        this.participantId = participantId;
    }
}
