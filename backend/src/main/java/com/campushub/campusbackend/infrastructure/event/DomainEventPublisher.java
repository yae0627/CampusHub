package com.campushub.campusbackend.infrastructure.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * 领域事件发布器，负责将领域事件发布到 Spring 的事件系统中。
 * 通过 ApplicationEventPublisher 实现事件的异步发布和处理。
 */
@Component
public class DomainEventPublisher {
    private static final Logger logger = LoggerFactory.getLogger(DomainEventPublisher.class);
    private final ApplicationEventPublisher applicationEventPublisher;

    public DomainEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    public void publish(DomainEvent event) {
        try {
            logger.info("Publishing domain event: {}", 
                event.getClass().getSimpleName());
            applicationEventPublisher.publishEvent(event);
        } catch (Exception e) {
            logger.error("Error publishing domain event: {}", event.getClass().getSimpleName(), e);
            // 这里可以选择抛出运行时异常，或者记录错误后继续执行
            throw new RuntimeException("Failed to publish domain event: " + event.getClass().getSimpleName(), e);
        }
    }
}
