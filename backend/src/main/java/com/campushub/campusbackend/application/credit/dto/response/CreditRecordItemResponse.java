package com.campushub.campusbackend.application.credit.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 信用变动记录项响应数据。
 */
public class CreditRecordItemResponse {
    private Long recordId;
    private Long userId;
    private BigDecimal delta;
    private String reason;
    private Long relatedId;
    private LocalDateTime createdDate;

    public CreditRecordItemResponse() {
    }

    public CreditRecordItemResponse(Long recordId, Long userId, BigDecimal delta, 
                                   String reason, Long relatedId, LocalDateTime createdDate) {
        this.recordId = recordId;
        this.userId = userId;
        this.delta = delta;
        this.reason = reason;
        this.relatedId = relatedId;
        this.createdDate = createdDate;
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public BigDecimal getDelta() {
        return delta;
    }

    public void setDelta(BigDecimal delta) {
        this.delta = delta;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getRelatedId() {
        return relatedId;
    }

    public void setRelatedId(Long relatedId) {
        this.relatedId = relatedId;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
}
