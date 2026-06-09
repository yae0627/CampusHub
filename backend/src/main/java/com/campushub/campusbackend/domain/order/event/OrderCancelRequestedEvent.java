package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单取消请求事件：当某一方申请取消（双方尚未都确认取消）时发布。
 *
 * 用于通知另一方"对方申请取消订单，等待你确认"。
 */
public class OrderCancelRequestedEvent extends DomainEvent {

    private final Long orderId;
    private final Long demandId;
    private final Long operatorId;
    private final Long targetUserId;

    public OrderCancelRequestedEvent(Long orderId, Long demandId,
                                      Long operatorId, Long targetUserId) {
        super();
        this.orderId = orderId;
        this.demandId = demandId;
        this.operatorId = operatorId;
        this.targetUserId = targetUserId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getDemandId() {
        return demandId;
    }

    /** 发起取消申请的用户 ID。 */
    public Long getOperatorId() {
        return operatorId;
    }

    /** 需要被通知的对方用户 ID。 */
    public Long getTargetUserId() {
        return targetUserId;
    }
}
