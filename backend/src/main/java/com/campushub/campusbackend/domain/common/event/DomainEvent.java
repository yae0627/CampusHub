package com.campushub.campusbackend.domain.common.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 领域事件基类。
 * <p>
 * 领域事件是领域模型中的重要概念，代表领域内发生的具有业务意义的事件。
 * 每个领域事件都包含一个唯一标识和发生时间戳，便于事件追踪和处理。
 */

public abstract class DomainEvent {
    private final UUID eventId;
    private final LocalDateTime occurredAt;

    public DomainEvent() {
        this.eventId = UUID.randomUUID();
        this.occurredAt = LocalDateTime.now();
    }

    public UUID getEventId() {
        return eventId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }
}
