package com.campushub.campusbackend.application.report.dto.request;

/**
 * 裁定举报请求。
 */
public class AdjudicateReportRequest {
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
