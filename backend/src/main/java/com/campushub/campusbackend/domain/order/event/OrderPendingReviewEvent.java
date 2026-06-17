package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单待评价事件：当双方都确认完成，订单进入 PENDING_REVIEW 状态时发布。
 *
 * 用于触发：
 * 1. 提醒双方互相评价
 * 2. 订单状态变更通知
 */
public class OrderPendingReviewEvent extends DomainEvent {

    private final Long orderId;
    private final Long clientId;
    private final Long providerId;

    public OrderPendingReviewEvent(Long orderId, Long clientId, Long providerId) {
        super();
        this.orderId = orderId;
        this.clientId = clientId;
        this.providerId = providerId;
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
}
