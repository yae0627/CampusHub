package com.campushub.campusbackend.application.dispute.dto.response;

import java.time.LocalDateTime;

/**
 * 发起纠纷投诉响应 DTO。
 */
public class CreateDisputeResponse {

    private Long disputeId;
    private Long orderId;
    private String status;
    private LocalDateTime createdDate;

    public Long getDisputeId() {
        return disputeId;
    }

    public void setDisputeId(Long disputeId) {
        this.disputeId = disputeId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
}
