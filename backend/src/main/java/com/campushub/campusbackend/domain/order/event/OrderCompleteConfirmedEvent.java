package com.campushub.campusbackend.domain.order.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 订单完成确认事件：当某一方确认完成（双方尚未都确认）时发布。
 *
 * 用于通知另一方"对方已确认完成，等待你确认"。
 */
public class OrderCompleteConfirmedEvent extends DomainEvent {

    private final Long orderId;
    private final Long demandId;
    private final Long operatorId;
    private final Long targetUserId;

    public OrderCompleteConfirmedEvent(Long orderId, Long demandId,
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

    /** 发起确认完成操作的用户 ID。 */
    public Long getOperatorId() {
        return operatorId;
    }

    /** 需要被通知的对方用户 ID。 */
    public Long getTargetUserId() {
        return targetUserId;
    }
}
