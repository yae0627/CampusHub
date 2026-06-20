package com.campushub.campusbackend.infrastructure.persistence.conversation.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataMessageImageJpaRepository
        extends JpaRepository<MessageImageJpaEntity, Long> {

    List<MessageImageJpaEntity> findByMessageIdOrderByDisplayOrderAsc(Long messageId);

    List<MessageImageJpaEntity> findByMessageIdInOrderByDisplayOrderAsc(List<Long> messageIds);

    void deleteByMessageId(Long messageId);
}
