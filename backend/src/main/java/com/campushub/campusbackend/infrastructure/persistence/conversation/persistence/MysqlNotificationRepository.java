package com.campushub.campusbackend.infrastructure.persistence.conversation.persistence;

import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;
import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;
import com.campushub.campusbackend.infrastructure.persistence.conversation.jpa.NotificationJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.conversation.jpa.SpringDataNotificationJpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 Spring Data JPA 的通知仓储实现。
 */
@Repository
@Primary
public class MysqlNotificationRepository implements NotificationRepository {
    private final SpringDataNotificationJpaRepository jpaRepository;

    public MysqlNotificationRepository(SpringDataNotificationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Notification> findById(Long notificationId) {
        return jpaRepository.findById(notificationId).map(this::toDomain);
    }

    @Override
    public List<Notification> findByRecipientId(Long recipientId, MessageType type,
                                                  Boolean isRead, int page, int pageSize) {
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 20 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize);
        return jpaRepository.findByRecipientId(recipientId, type, isRead, pageable)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public long countByRecipientId(Long recipientId) {
        return jpaRepository.countByRecipientId(recipientId);
    }

    @Override
    @Transactional
    public void save(Notification notification) {
        NotificationJpaEntity saved = jpaRepository.save(toEntity(notification));
        notification.setNotificationId(saved.getNotificationId());
    }

    @Override
    @Transactional
    public int markAsRead(Long notificationId, Long recipientId) {
        return jpaRepository.markAsRead(notificationId, recipientId);
    }

    @Override
    @Transactional
    public int markAllAsRead(Long recipientId) {
        return jpaRepository.markAllAsRead(recipientId);
    }

    @Override
    public int countUnreadByRecipientId(Long recipientId) {
        return jpaRepository.countUnreadByRecipientId(recipientId);
    }

    @Override
    public boolean existsById(Long notificationId) {
        return jpaRepository.existsById(notificationId);
    }

    private Notification toDomain(NotificationJpaEntity entity) {
        Notification notification = new Notification();
        notification.setNotificationId(entity.getNotificationId());
        notification.setRecipientId(entity.getRecipientId());
        notification.setType(entity.getType());
        notification.setTitle(entity.getTitle());
        notification.setContent(entity.getContent());
        notification.setIsRead(entity.getIsRead());
        notification.setRelatedId(entity.getRelatedId());
        notification.setCreatedDate(entity.getCreatedDate());
        return notification;
    }

    private NotificationJpaEntity toEntity(Notification notification) {
        NotificationJpaEntity entity = new NotificationJpaEntity();
        entity.setNotificationId(notification.getNotificationId());
        entity.setRecipientId(notification.getRecipientId());
        entity.setType(notification.getType());
        entity.setTitle(notification.getTitle());
        entity.setContent(notification.getContent());
        entity.setIsRead(notification.getIsRead());
        entity.setRelatedId(notification.getRelatedId());
        entity.setCreatedDate(defaultDate(notification.getCreatedDate()));
        return entity;
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }
}
