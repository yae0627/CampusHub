package com.campushub.campusbackend.infrastructure.persistence.conversation.jpa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Spring Data JPA 会话仓储。
 */
public interface SpringDataConversationJpaRepository extends JpaRepository<ConversationJpaEntity, Long> {

    /**
     * 查询用户参与的所有会话（user_id_1 或 user_id_2 匹配），按最后消息时间倒序。
     */
    @Query("SELECT c FROM ConversationJpaEntity c "
        + "WHERE (c.userId1 = :userId OR c.userId2 = :userId) "
        + "ORDER BY c.lastMessageTime DESC NULLS LAST")
    Page<ConversationJpaEntity> findByUserId(@Param("userId") Long userId, Pageable pageable);

    /** 根据两个用户查找已有会话。 */
    @Query("SELECT c FROM ConversationJpaEntity c "
        + "WHERE (c.userId1 = :uid1 AND c.userId2 = :uid2) "
        + "OR (c.userId1 = :uid2 AND c.userId2 = :uid1)")
    Optional<ConversationJpaEntity> findByUserIds(@Param("uid1") Long userId1,
                                                    @Param("uid2") Long userId2);

    /** 更新会话的最后一条消息信息。 */
    @Modifying
    @Query("UPDATE ConversationJpaEntity c SET c.lastMessageId = :messageId, "
        + "c.lastMessageTime = :sendTime, c.updatedDate = CURRENT_TIMESTAMP "
        + "WHERE c.conversationId = :conversationId")
    int updateLastMessage(@Param("conversationId") Long conversationId,
                           @Param("messageId") Long messageId,
                           @Param("sendTime") LocalDateTime sendTime);
}
