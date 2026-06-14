package com.campushub.campusbackend.application.communication.service;

import com.campushub.campusbackend.application.communication.dto.request.GetOrCreateConversationRequest;
import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import java.util.List;

/**
 * 会话应用服务接口。
 */
public interface ConversationApplicationService {

    /**
     * 获取当前用户的会话列表。
     */
    List<ConversationResponse> getConversations(Long currentUserId, String keyword);

    /**
     * 获取会话消息列表（分页）。
     */
    MessagePageResponse getConversationMessages(Long conversationId, Long currentUserId,
                                                  int pageNum, int pageSize);

    /**
     * 标记会话所有消息已读。
     */
    void markConversationRead(Long conversationId, Long currentUserId);

    /**
     * 获取或创建与指定参与者的会话。
     */
    ConversationResponse getOrCreateConversation(Long currentUserId, GetOrCreateConversationRequest request);
}
