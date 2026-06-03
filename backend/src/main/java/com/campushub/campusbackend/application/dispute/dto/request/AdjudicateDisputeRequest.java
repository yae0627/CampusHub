package com.campushub.campusbackend.application.dispute.dto.request;

/**
 * 裁定纠纷请求。
 */
public class AdjudicateDisputeRequest {
    private String decision;
    private String reason;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
