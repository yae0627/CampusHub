package com.campushub.campusbackend.infrastructure.persistence.conversation.persistence;

import com.campushub.campusbackend.domain.communication.model.Conversation;
import com.campushub.campusbackend.domain.communication.repository.ConversationRepository;
import com.campushub.campusbackend.infrastructure.persistence.conversation.jpa.ConversationJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.conversation.jpa.SpringDataConversationJpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 Spring Data JPA 的会话仓储实现。
 */
@Repository
@Primary
public class MysqlConversationRepository implements ConversationRepository {
    private final SpringDataConversationJpaRepository jpaRepository;

    public MysqlConversationRepository(SpringDataConversationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Conversation> findById(Long conversationId) {
        return jpaRepository.findById(conversationId).map(this::toDomain);
    }

    @Override
    public List<Conversation> findByUserId(Long userId, String keyword, int page, int pageSize) {
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 20 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize);
        // 关键词搜索暂不支持在 SQL 层做 JOIN，此处仅按用户 ID 过滤；
        // 调用方可在拿到结果后按 participantName 做内存筛选。
        return jpaRepository.findByUserId(userId, pageable)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public Optional<Conversation> findByUserIds(Long userId1, Long userId2) {
        return jpaRepository.findByUserIds(userId1, userId2).map(this::toDomain);
    }

    @Override
    @Transactional
    public void save(Conversation conversation) {
        ConversationJpaEntity saved = jpaRepository.save(toEntity(conversation));
        conversation.setConversationId(saved.getConversationId());
    }

    @Override
    @Transactional
    public void updateLastMessage(Long conversationId, Long messageId, LocalDateTime sendTime) {
        jpaRepository.updateLastMessage(conversationId, messageId, sendTime);
    }

    @Override
    public boolean existsById(Long conversationId) {
        return jpaRepository.existsById(conversationId);
    }

    private Conversation toDomain(ConversationJpaEntity entity) {
        Conversation conversation = new Conversation();
        conversation.setConversationId(entity.getConversationId());
        conversation.setUserId1(entity.getUserId1());
        conversation.setUserId2(entity.getUserId2());
        conversation.setLastMessageId(entity.getLastMessageId());
        conversation.setLastMessageTime(entity.getLastMessageTime());
        conversation.setCreatedDate(entity.getCreatedDate());
        conversation.setUpdatedDate(entity.getUpdatedDate());
        return conversation;
    }

    private ConversationJpaEntity toEntity(Conversation conversation) {
        ConversationJpaEntity entity = new ConversationJpaEntity();
        entity.setConversationId(conversation.getConversationId());
        entity.setUserId1(conversation.getUserId1());
        entity.setUserId2(conversation.getUserId2());
        entity.setLastMessageId(conversation.getLastMessageId());
        entity.setLastMessageTime(conversation.getLastMessageTime());
        entity.setCreatedDate(defaultDate(conversation.getCreatedDate()));
        entity.setUpdatedDate(defaultDate(conversation.getUpdatedDate()));
        return entity;
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }
}
