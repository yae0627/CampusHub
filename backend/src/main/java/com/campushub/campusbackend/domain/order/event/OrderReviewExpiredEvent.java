package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单评价过期事件：当订单待评价超过48小时仍未评价时发布。
 *
 * 用于触发：
 * 1. 未评价方信用惩罚
 * 2. 已评价方基础分补偿
 * 3. 通知双方评价截止
 */
public class OrderReviewExpiredEvent extends DomainEvent {

    private final Long orderId;
    private final Long clientId;
    private final Long providerId;
    private final Long nonReviewerId;
    private final Long reviewerId;

    public OrderReviewExpiredEvent(Long orderId, Long clientId, Long providerId,
                                    Long nonReviewerId, Long reviewerId) {
        super();
        this.orderId = orderId;
        this.clientId = clientId;
        this.providerId = providerId;
        this.nonReviewerId = nonReviewerId;
        this.reviewerId = reviewerId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getClientId() {
        return clientId;
    }

    public Long getProviderId() {
        return providerId;
    }

    public Long getNonReviewerId() {
        return nonReviewerId;
    }

    public Long getReviewerId() {
        return reviewerId;
    }
}
