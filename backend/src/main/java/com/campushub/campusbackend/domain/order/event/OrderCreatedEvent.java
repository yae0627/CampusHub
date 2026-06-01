package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单创建事件：当新订单生成时发布。
 *
 * 用于触发：
 * 1. 通知双方订单已创建
 * 2. 订单相关通知（ORDER_NOTIFICATION）
 */
public class OrderCreatedEvent extends DomainEvent {

    private final Long orderId;
    private final Long demandId;
    private final Long clientId;
    private final Long providerId;

    public OrderCreatedEvent(Long orderId, Long demandId, Long clientId, Long providerId) {
        super();
        this.orderId = orderId;
        this.demandId = demandId;
        this.clientId = clientId;
        this.providerId = providerId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getDemandId() {
        return demandId;
    }

    public Long getClientId() {
        return clientId;
    }

    public Long getProviderId() {
        return providerId;
    }
}
