package com.campushub.campusbackend.domain.dispute.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;

/**
 * 纠纷创建事件：当用户发起纠纷时发布，用于触发订单状态流转至 IN_DISPUTE，并通知相关用户
 */
public class DisputeCreatedEvent extends DomainEvent {

    private final Long disputeId;
    private final Long orderId;
    private final Long complainantId;
    private final Long respondentId;

    public DisputeCreatedEvent(Long disputeId, Long orderId,
                                Long complainantId, Long respondentId) {
        this.disputeId = disputeId;
        this.orderId = orderId;
        this.complainantId = complainantId;
        this.respondentId = respondentId;
    }

    public Long getDisputeId() {
        return disputeId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getComplainantId() {
        return complainantId;
    }

    public Long getRespondentId() {
        return respondentId;
    }
}
