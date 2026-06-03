package com.campushub.campusbackend.application.report.dto.response;

import java.time.LocalDateTime;

/**
 * 裁定举报响应。
 */
public class AdjudicateReportResponse {
    private Long reportId;
    private String status;
    private String decision;
    private LocalDateTime handledDate;

    public Long getReportId() {
        return reportId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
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

    public LocalDateTime getHandledDate() {
        return handledDate;
    }

    public void setHandledDate(LocalDateTime handledDate) {
        this.handledDate = handledDate;
    }
}
