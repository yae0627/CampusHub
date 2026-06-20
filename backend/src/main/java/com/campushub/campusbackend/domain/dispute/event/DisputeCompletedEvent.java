package com.campushub.campusbackend.domain.dispute.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.DisputeStatus;
import java.time.LocalDateTime;

/**
 * 纠纷完成事件：管理员裁定 / 投诉方和解 / 投诉方撤回时发布。
 *
 * 该事件携带纠纷结果，用于：
 * 1. 信用分计算：败诉方扣除信用分（和解/撤回时跳过）
 * 2. 纠纷状态通知：通知双方当事人结果
 */
public class DisputeCompletedEvent extends DomainEvent {

    private final Long disputeId;
    private final Long orderId;
    private final Long complainantId;
    private final Long respondentId;
    private final DisputeStatus status;
    private final String resolution;
    private final int supportingCount;
    private final int opposingCount;
    private final LocalDateTime resolvedDate;
    private final AdjudicateDecision decision;
    private final boolean noCreditImpact;

    public DisputeCompletedEvent(Long disputeId, Long orderId,
                                  Long complainantId, Long respondentId,
                                  DisputeStatus status, String resolution,
                                  int supportingCount, int opposingCount,
                                  LocalDateTime resolvedDate, AdjudicateDecision decision) {
        this(disputeId, orderId, complainantId, respondentId, status, resolution,
            supportingCount, opposingCount, resolvedDate, decision, false);
    }

    public DisputeCompletedEvent(Long disputeId, Long orderId,
                                  Long complainantId, Long respondentId,
                                  DisputeStatus status, String resolution,
                                  int supportingCount, int opposingCount,
                                  LocalDateTime resolvedDate, AdjudicateDecision decision,
                                  boolean noCreditImpact) {
        this.disputeId = disputeId;
        this.orderId = orderId;
        this.complainantId = complainantId;
        this.respondentId = respondentId;
        this.status = status;
        this.resolution = resolution;
        this.supportingCount = supportingCount;
        this.opposingCount = opposingCount;
        this.resolvedDate = resolvedDate;
        this.decision = decision;
        this.noCreditImpact = noCreditImpact;
    }

    /**
     * 判断纠纷是否被裁定为投诉成立（RESOLVED）。
     */
    public boolean isResolved() {
        return this.status == DisputeStatus.RESOLVED;
    }

    /**
     * 判断纠纷是否被驳回（REJECTED）。
     */
    public boolean isRejected() {
        return this.status == DisputeStatus.REJECTED;
    }

    // ---------- Getters ----------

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

    public DisputeStatus getStatus() {
        return status;
    }

    public String getResolution() {
        return resolution;
    }

    public int getSupportingCount() {
        return supportingCount;
    }

    public int getOpposingCount() {
        return opposingCount;
    }

    public LocalDateTime getResolvedDate() {
        return resolvedDate;
    }

    public AdjudicateDecision getDecision() {
        return decision;
    }

    public boolean isNoCreditImpact() {
        return noCreditImpact;
    }
}
