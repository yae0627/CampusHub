package com.campushub.campusbackend.application.communication.service;

import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import java.util.List;

/**
 * 会话应用服务接口。
 */
public interface ConversationApplicationService {

    /**
     * 获取当前用户的会话列表。
     *
     * @param currentUserId 当前用户 ID
     * @param keyword       对方昵称搜索关键词（可选）
     * @return 会话列表
     */
    List<ConversationResponse> getConversations(Long currentUserId, String keyword);

    /**
     * 获取会话消息列表（分页）。
     *
     * @param conversationId 会话 ID
     * @param currentUserId  当前用户 ID
     * @param pageNum        页码
     * @param pageSize       每页条数
     * @return 分页消息
     */
    MessagePageResponse getConversationMessages(Long conversationId, Long currentUserId,
                                                  int pageNum, int pageSize);

    /**
     * 标记会话所有消息已读。
     *
     * @param conversationId 会话 ID
     * @param currentUserId  当前用户 ID
     */
    void markConversationRead(Long conversationId, Long currentUserId);
}
