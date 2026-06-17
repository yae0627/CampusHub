package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单完成确认撤销事件：当某一方撤销确认完成时发布。
 */
public class OrderCompleteRevokedEvent extends DomainEvent {

    private final Long orderId;
    private final Long demandId;
    private final Long operatorId;
    private final Long targetUserId;

    public OrderCompleteRevokedEvent(Long orderId, Long demandId,
                                     Long operatorId, Long targetUserId) {
        super();
        this.orderId = orderId;
        this.demandId = demandId;
        this.operatorId = operatorId;
        this.targetUserId = targetUserId;
    }

    public Long getOrderId() { return orderId; }
    public Long getDemandId() { return demandId; }
    public Long getOperatorId() { return operatorId; }
    public Long getTargetUserId() { return targetUserId; }
}
