package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单取消申请撤销事件：当某一方撤销取消申请时发布。
 */
public class OrderCancelRequestRevokedEvent extends DomainEvent {

    private final Long orderId;
    private final Long demandId;
    private final Long operatorId;
    private final Long targetUserId;

    public OrderCancelRequestRevokedEvent(Long orderId, Long demandId,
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
