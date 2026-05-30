package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.dispute.event.DisputeCreatedEvent;
import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.event.OrderCompletedEvent;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.review.event.ReviewCreatedEvent;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单状态流转事件监听器。
 * 统一处理评价创建、纠纷创建等事件，驱动订单状态机流转。
 */
@Component
public class OrderStateEventListener {

    private static final Logger logger = LoggerFactory.getLogger(OrderStateEventListener.class);

    private final OrderRepository orderRepository;
    private final DomainEventPublisher domainEventPublisher;

    public OrderStateEventListener(OrderRepository orderRepository,
                                   DomainEventPublisher domainEventPublisher) {
        this.orderRepository = orderRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    /**
     * 评价创建事件 → 订单确认评价，双方评价完后订单变为 COMPLETED。
     */
    @EventListener
    @Transactional
    public void onReviewCreated(ReviewCreatedEvent event) {
        try {
            logger.info("处理 ReviewCreatedEvent: 订单ID={}, 评价人={}",
                event.getOrderId(), event.getFromUserId());

            Order order = orderRepository.findById(event.getOrderId())
                .orElseThrow(() -> new RuntimeException("订单不存在: " + event.getOrderId()));

            order.confirmReview(event.getFromUserId());
            orderRepository.save(order);

            if (order.getStatus() == OrderStatus.COMPLETED) {
                logger.info("订单双方都已完成评价，发布 OrderCompletedEvent: 订单ID={}",
                    order.getOrderId());
                domainEventPublisher.publish(new OrderCompletedEvent(
                    order.getOrderId(),
                    order.getClientId(),
                    order.getProviderId()
                ));
            }
        } catch (Exception e) {
            logger.error("处理 ReviewCreatedEvent 失败: 订单ID={}", event.getOrderId(), e);
        }
    }

    /**
     * 纠纷创建事件 → 订单状态流转至 IN_DISPUTE。
     */
    @EventListener
    @Transactional
    public void onDisputeCreated(DisputeCreatedEvent event) {
        try {
            logger.info("处理 DisputeCreatedEvent: 纠纷ID={}, 订单ID={}",
                event.getDisputeId(), event.getOrderId());

            Order order = orderRepository.findById(event.getOrderId())
                .orElseThrow(() -> new RuntimeException("订单不存在: " + event.getOrderId()));

            order.markDisputed();
            orderRepository.save(order);

            logger.info("订单已标记为纠纷中: 订单ID={}", event.getOrderId());
        } catch (Exception e) {
            logger.error("处理 DisputeCreatedEvent 失败: 纠纷ID={}", event.getDisputeId(), e);
        }
    }
}
