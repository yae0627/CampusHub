package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单完成事件。
 * 当双方都完成评价，订单状态变为 COMPLETED 时发布。
 * 用于触发信用积分计算、通知等操作。
 */
public class OrderCompletedEvent extends DomainEvent {
    private final Long orderId;
    private final Long clientId;
    private final Long providerId;

    public OrderCompletedEvent(Long orderId, Long clientId, Long providerId) {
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
