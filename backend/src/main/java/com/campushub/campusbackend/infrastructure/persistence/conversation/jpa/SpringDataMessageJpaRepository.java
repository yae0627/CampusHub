package com.campushub.campusbackend.infrastructure.persistence.conversation.jpa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 消息仓储。
 */
public interface SpringDataMessageJpaRepository extends JpaRepository<MessageJpaEntity, Long> {

    /**
     * 分页查询会话消息（排除当前用户已软删除的），按发送时间倒序（最新在前）。
     */
    @Query("SELECT m FROM MessageJpaEntity m WHERE m.conversationId = :conversationId "
        + "AND NOT (m.senderId = :userId AND m.isDeletedBySender = true) "
        + "AND NOT (m.receiverId = :userId AND m.isDeletedByReceiver = true) "
        + "ORDER BY m.sendTime DESC")
    Page<MessageJpaEntity> findByConversationIdVisibleToUser(
        @Param("conversationId") Long conversationId,
        @Param("userId") Long userId,
        Pageable pageable);

    /** 统计会话中当前用户可见的消息数。 */
    @Query("SELECT COUNT(m) FROM MessageJpaEntity m WHERE m.conversationId = :conversationId "
        + "AND NOT (m.senderId = :userId AND m.isDeletedBySender = true) "
        + "AND NOT (m.receiverId = :userId AND m.isDeletedByReceiver = true)")
    long countByConversationIdVisibleToUser(@Param("conversationId") Long conversationId,
                                             @Param("userId") Long userId);

    /** 将指定会话中接收者为指定用户的消息全部标记为已读。 */
    @Modifying
    @Query("UPDATE MessageJpaEntity m SET m.isRead = true "
        + "WHERE m.conversationId = :conversationId AND m.receiverId = :receiverId AND m.isRead = false")
    int markAllReadInConversation(@Param("conversationId") Long conversationId,
                                   @Param("receiverId") Long receiverId);

    /** 统计用户在所有会话中的未读消息总数（接收者且未删除且未读）。 */
    @Query("SELECT COUNT(m) FROM MessageJpaEntity m "
        + "WHERE m.receiverId = :receiverId AND m.isRead = false AND m.isDeletedByReceiver = false")
    int countUnreadByReceiverId(@Param("receiverId") Long receiverId);

    /** 统计指定会话中用户的未读消息数。 */
    @Query("SELECT COUNT(m) FROM MessageJpaEntity m "
        + "WHERE m.conversationId = :conversationId AND m.receiverId = :receiverId "
        + "AND m.isRead = false AND m.isDeletedByReceiver = false")
    int countUnreadByConversationId(@Param("conversationId") Long conversationId,
                                     @Param("receiverId") Long receiverId);

    /** 获取会话中最后一条消息（排除已撤回的）。 */
    @Query("SELECT m FROM MessageJpaEntity m WHERE m.conversationId = :conversationId "
        + "AND m.isRecalled = false ORDER BY m.sendTime DESC")
    Page<MessageJpaEntity> findLastByConversationId(@Param("conversationId") Long conversationId,
                                                     Pageable pageable);
}
