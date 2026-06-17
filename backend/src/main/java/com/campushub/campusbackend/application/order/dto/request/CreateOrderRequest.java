package com.campushub.campusbackend.application.order.dto.request;

/**
 * 创建订单请求参数。
 */
public class CreateOrderRequest {
    private Long demandId;

    public Long getDemandId() {
        return demandId;
    }

    public void setDemandId(Long demandId) {
        this.demandId = demandId;
    }
}
