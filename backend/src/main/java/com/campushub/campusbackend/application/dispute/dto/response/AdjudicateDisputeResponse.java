package com.campushub.campusbackend.application.dispute.dto.response;

import java.time.LocalDateTime;

/**
 * 裁定纠纷响应。
 */
public class AdjudicateDisputeResponse {
    private Long disputeId;
    private String status;
    private String decision;
    private LocalDateTime resolvedDate;

    public Long getDisputeId() {
        return disputeId;
    }

    public void setDisputeId(Long disputeId) {
        this.disputeId = disputeId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public LocalDateTime getResolvedDate() {
        return resolvedDate;
    }

    public void setResolvedDate(LocalDateTime resolvedDate) {
        this.resolvedDate = resolvedDate;
    }
}
