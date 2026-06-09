package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单取消事件：当双方都确认取消，订单状态变为 CANCELED 时发布。
 *
 * 用于触发：
 * 1. 通知双方订单已取消
 * 2. 释放需求状态等后续处理
 */
public class OrderCanceledEvent extends DomainEvent {

    private final Long orderId;
    private final Long demandId;
    private final Long clientId;
    private final Long providerId;

    public OrderCanceledEvent(Long orderId, Long demandId, Long clientId, Long providerId) {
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
