package com.campushub.campusbackend.application.dispute.dto.request;

import java.util.List;

/**
 * 发起纠纷投诉请求 DTO。
 */
public class CreateDisputeRequest {

    private Long orderId;
    private String reason;
    private List<Long> images;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<Long> getImages() {
        return images;
    }

    public void setImages(List<Long> images) {
        this.images = images;
    }
}
