package com.campushub.campusbackend.domain.communication.repository;

import java.util.List;
import java.util.Optional;

import com.campushub.campusbackend.domain.communication.model.Message;

/**
 * 消息仓储接口。
 */
public interface MessageRepository {

    Optional<Message> findById(Long messageId);

    /**
     * 分页查询指定会话的消息列表（按发送时间正序）。
     * 自动排除当前用户已软删除的消息。
     *
     * @param conversationId 会话 ID
     * @param currentUserId  当前用户 ID（用于过滤软删除）
     * @param page 页码（从 1 开始）
     * @param pageSize 每页条数
     * @return 消息列表
     */
    List<Message> findByConversationId(Long conversationId, Long currentUserId, int page, int pageSize);

    /** 统计指定会话的消息总数（排除当前用户已软删除的）。 */
    long countByConversationId(Long conversationId, Long currentUserId);

    void save(Message message);

    /** 将指定会话中接收者为指定用户的消息全部标记为已读。 */
    int markAllReadInConversation(Long conversationId, Long receiverId);

    /** 统计用户在所有会话中的未读消息总数（排除已删除）。 */
    int countUnreadByReceiverId(Long receiverId);

    /** 统计指定会话中指定用户的未读消息数。 */
    int countUnreadByConversationIdAndReceiverId(Long conversationId, Long receiverId);

    /** 查找会话的最后一条消息（用于显示预览）。 */
    Optional<Message> findLastMessageByConversationId(Long conversationId);

    boolean existsById(Long messageId);
}
