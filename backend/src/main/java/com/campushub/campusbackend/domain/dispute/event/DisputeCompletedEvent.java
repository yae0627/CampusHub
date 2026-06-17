package com.campushub.campusbackend.domain.dispute.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.DisputeStatus;
import java.time.LocalDateTime;

/**
 * 纠纷裁定完成事件：当管理员对纠纷做出裁定（RESOLVED 或 REJECTED）时发布。
 * 
 * 该事件携带纠纷裁定结果，用于：
 * 1. 信用分计算：败诉方扣除信用分
 * 2. 纠纷状态通知：通知双方当事人裁定结果
 * 
 * 纠纷是一种社区仲裁机制，通过公众投票辅助管理员做出公正裁定。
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

    /**
     * 构造纠纷裁定完成事件。
     *
     * @param disputeId       纠纷ID
     * @param orderId         关联订单ID
     * @param complainantId   投诉人ID
     * @param respondentId    被投诉人ID
     * @param status          裁定后状态（RESOLVED 或 REJECTED）
     * @param resolution      裁定结论/驳回理由
     * @param supportingCount 支持票数
     * @param opposingCount   反对票数
     * @param resolvedDate    裁定时间
     */
    public DisputeCompletedEvent(Long disputeId, Long orderId,
                                  Long complainantId, Long respondentId,
                                  DisputeStatus status, String resolution,
                                  int supportingCount, int opposingCount,
                                  LocalDateTime resolvedDate, AdjudicateDecision decision) {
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
}
