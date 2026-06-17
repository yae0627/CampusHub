package com.campushub.campusbackend.infrastructure.scheduler;

import com.campushub.campusbackend.domain.order.event.OrderReviewExpiredEvent;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单评价过期自动截止调度器。
 * <p>
 * 每隔5分钟扫描一次，将 pendingReviewDate 超过 48 小时的 PENDING_REVIEW 订单强制完成，
 * 并发布 OrderReviewExpiredEvent 触发信用惩罚和通知。
 */
@Component
public class ReviewExpiryScheduler {

    private static final Logger logger = LoggerFactory.getLogger(ReviewExpiryScheduler.class);

    private final OrderRepository orderRepository;
    private final DomainEventPublisher eventPublisher;

    public ReviewExpiryScheduler(OrderRepository orderRepository,
                                  DomainEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(cron = "37 */5 * * * *")
    @Transactional
    public void autoExpirePendingReviews() {
        List<Order> expiredOrders = orderRepository.findExpiredPendingReviews();
        if (expiredOrders.isEmpty()) return;

        int count = 0;
        for (Order order : expiredOrders) {
            try {
                int flag = order.getPendingReviewFlag();
                Long nonReviewerId;
                Long reviewerId;

                // bit 0 (1) = client reviewed, bit 1 (2) = provider reviewed
                if (flag == 0) {
                    // 双方都没评价 → 两方都视为未评价方，随机选一方做"已评价方"处理
                    // 实际上双方都应该惩罚
                    logger.warn("订单双方均未评价: orderId={}, 跳过自动截止", order.getOrderId());
                    continue;
                } else if ((flag & 1) != 0 && (flag & 2) == 0) {
                    reviewerId = order.getClientId();
                    nonReviewerId = order.getProviderId();
                } else if ((flag & 1) == 0 && (flag & 2) != 0) {
                    reviewerId = order.getProviderId();
                    nonReviewerId = order.getClientId();
                } else {
                    // 双方都已评价，不应该出现在这里
                    continue;
                }

                order.expireReview();
                orderRepository.save(order);

                eventPublisher.publish(new OrderReviewExpiredEvent(
                    order.getOrderId(), order.getClientId(), order.getProviderId(),
                    nonReviewerId, reviewerId));

                count++;
                logger.info("订单评价过期自动截止: orderId={}, nonReviewerId={}, reviewerId={}",
                    order.getOrderId(), nonReviewerId, reviewerId);
            } catch (Exception e) {
                logger.error("订单评价过期自动截止失败: orderId={}", order.getOrderId(), e);
            }
        }
        if (count > 0) {
            logger.info("本次自动截止评价过期订单 {} 条", count);
        }
    }
}
