package com.campushub.campusbackend.infrastructure.persistence.conversation.persistence;

import com.campushub.campusbackend.domain.communication.model.Message;
import com.campushub.campusbackend.domain.communication.repository.MessageRepository;
import com.campushub.campusbackend.infrastructure.persistence.conversation.jpa.MessageJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.conversation.jpa.SpringDataMessageJpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 Spring Data JPA 的消息仓储实现。
 */
@Repository
@Primary
public class MysqlMessageRepository implements MessageRepository {
    private final SpringDataMessageJpaRepository jpaRepository;

    public MysqlMessageRepository(SpringDataMessageJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Message> findById(Long messageId) {
        return jpaRepository.findById(messageId).map(this::toDomain);
    }

    @Override
    public List<Message> findByConversationId(Long conversationId, Long currentUserId,
                                               int page, int pageSize) {
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 20 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize);
        return jpaRepository.findByConversationIdVisibleToUser(conversationId, currentUserId, pageable)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public long countByConversationId(Long conversationId, Long currentUserId) {
        return jpaRepository.countByConversationIdVisibleToUser(conversationId, currentUserId);
    }

    @Override
    @Transactional
    public void save(Message message) {
        MessageJpaEntity saved = jpaRepository.save(toEntity(message));
        message.setMessageId(saved.getMessageId());
    }

    @Override
    @Transactional
    public int markAllReadInConversation(Long conversationId, Long receiverId) {
        return jpaRepository.markAllReadInConversation(conversationId, receiverId);
    }

    @Override
    public int countUnreadByReceiverId(Long receiverId) {
        return jpaRepository.countUnreadByReceiverId(receiverId);
    }

    @Override
    public int countUnreadByConversationIdAndReceiverId(Long conversationId, Long receiverId) {
        return jpaRepository.countUnreadByConversationId(conversationId, receiverId);
    }

    @Override
    public Optional<Message> findLastMessageByConversationId(Long conversationId) {
        Pageable pageable = PageRequest.of(0, 1);
        return jpaRepository.findLastByConversationId(conversationId, pageable)
            .stream()
            .findFirst()
            .map(this::toDomain);
    }

    @Override
    public boolean existsById(Long messageId) {
        return jpaRepository.existsById(messageId);
    }

    private Message toDomain(MessageJpaEntity entity) {
        Message message = new Message();
        message.setMessageId(entity.getMessageId());
        message.setConversationId(entity.getConversationId());
        message.setSenderId(entity.getSenderId());
        message.setReceiverId(entity.getReceiverId());
        // 撤回的消息内容替换为提示文本
        if (entity.getIsRecalled()) {
            message.setContent("该消息已撤回");
        } else {
            message.setContent(entity.getContent());
        }
        message.setType(entity.getType());
        message.setIsRead(entity.getIsRead());
        message.setIsRecalled(entity.getIsRecalled());
        message.setIsDeletedBySender(entity.getIsDeletedBySender());
        message.setIsDeletedByReceiver(entity.getIsDeletedByReceiver());
        message.setSendTime(entity.getSendTime());
        message.setCreatedDate(entity.getCreatedDate());
        return message;
    }

    private MessageJpaEntity toEntity(Message message) {
        MessageJpaEntity entity = new MessageJpaEntity();
        entity.setMessageId(message.getMessageId());
        entity.setConversationId(message.getConversationId());
        entity.setSenderId(message.getSenderId());
        entity.setReceiverId(message.getReceiverId());
        entity.setContent(message.getContent());
        entity.setType(message.getType());
        entity.setIsRead(message.getIsRead());
        entity.setIsRecalled(message.getIsRecalled());
        entity.setIsDeletedBySender(message.getIsDeletedBySender());
        entity.setIsDeletedByReceiver(message.getIsDeletedByReceiver());
        entity.setSendTime(defaultDate(message.getSendTime()));
        entity.setCreatedDate(defaultDate(message.getCreatedDate()));
        return entity;
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }
}
