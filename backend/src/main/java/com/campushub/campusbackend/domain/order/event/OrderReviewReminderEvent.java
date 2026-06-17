package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

import java.time.LocalDateTime;

/**
 * 订单评价提醒事件：当用户访问系统时，如果存在尚未评价的订单且接近48小时截止时间，发布此事件。
 *
 * 用于触发：
 * 1. 提醒用户尽快评价
 * 2. 超时后的信用惩罚
 */
public class OrderReviewReminderEvent extends DomainEvent {

    private final Long orderId;
    private final Long userId;
    private final LocalDateTime pendingReviewDate;
    private final LocalDateTime deadline;

    public OrderReviewReminderEvent(Long orderId, Long userId,
                                     LocalDateTime pendingReviewDate) {
        super();
        this.orderId = orderId;
        this.userId = userId;
        this.pendingReviewDate = pendingReviewDate;
        this.deadline = pendingReviewDate.plusHours(48);
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getUserId() {
        return userId;
    }

    public LocalDateTime getPendingReviewDate() {
        return pendingReviewDate;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }
}
