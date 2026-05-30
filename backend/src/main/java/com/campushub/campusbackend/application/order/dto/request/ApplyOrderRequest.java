package com.campushub.campusbackend.application.order.dto.request;

/**
 * 申请接单请求参数。
 */
public class ApplyOrderRequest {
    private Long demandId;

    public Long getDemandId() {
        return demandId;
    }

    public void setDemandId(Long demandId) {
        this.demandId = demandId;
    }
}
