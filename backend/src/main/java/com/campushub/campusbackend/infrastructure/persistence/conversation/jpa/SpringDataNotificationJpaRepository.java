package com.campushub.campusbackend.infrastructure.persistence.conversation.jpa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campushub.campusbackend.domain.communication.enums.MessageType;

/**
 * Spring Data JPA 通知仓储。
 */
public interface SpringDataNotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {

    /** 按接收者分页查询通知，支持类型和已读状态筛选（按创建时间倒序）。 */
    @Query("SELECT n FROM NotificationJpaEntity n WHERE n.recipientId = :recipientId "
        + "AND (:type IS NULL OR n.type = :type) "
        + "AND (:isRead IS NULL OR n.isRead = :isRead) "
        + "ORDER BY n.createdDate DESC")
    Page<NotificationJpaEntity> findByRecipientId(@Param("recipientId") Long recipientId,
                                                    @Param("type") MessageType type,
                                                    @Param("isRead") Boolean isRead,
                                                    Pageable pageable);

    /** 统计接收者的通知总数。 */
    long countByRecipientId(Long recipientId);

    /** 标记单条通知已读。 */
    @Modifying
    @Query("UPDATE NotificationJpaEntity n SET n.isRead = true "
        + "WHERE n.notificationId = :notificationId AND n.recipientId = :recipientId")
    int markAsRead(@Param("notificationId") Long notificationId,
                    @Param("recipientId") Long recipientId);

    /** 标记接收者所有通知已读。 */
    @Modifying
    @Query("UPDATE NotificationJpaEntity n SET n.isRead = true "
        + "WHERE n.recipientId = :recipientId AND n.isRead = false")
    int markAllAsRead(@Param("recipientId") Long recipientId);

    /** 统计接收者的未读通知数量。 */
    @Query("SELECT COUNT(n) FROM NotificationJpaEntity n "
        + "WHERE n.recipientId = :recipientId AND n.isRead = false")
    int countUnreadByRecipientId(@Param("recipientId") Long recipientId);
}
