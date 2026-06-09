package com.campushub.campusbackend.domain.communication.repository;

import java.util.List;
import java.util.Optional;

import com.campushub.campusbackend.domain.communication.model.Conversation;

/**
 * 会话仓储接口。
 */
public interface ConversationRepository {

    Optional<Conversation> findById(Long conversationId);

    /**
     * 查询用户参与的所有会话，按最后消息时间倒序排列。
     *
     * @param userId  用户 ID
     * @param keyword 按对方昵称搜索（可选）
     * @param page    页码（从 1 开始）
     * @param pageSize 每页条数
     * @return 会话列表
     */
    List<Conversation> findByUserId(Long userId, String keyword, int page, int pageSize);

    /** 根据两个用户查找已有的会话。 */
    Optional<Conversation> findByUserIds(Long userId1, Long userId2);

    void save(Conversation conversation);

    /** 更新会话的最后一条消息信息。 */
    void updateLastMessage(Long conversationId, Long messageId, java.time.LocalDateTime sendTime);

    boolean existsById(Long conversationId);
}
