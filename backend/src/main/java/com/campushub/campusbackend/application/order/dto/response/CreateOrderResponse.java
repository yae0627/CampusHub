package com.campushub.campusbackend.application.order.dto.response;

/**
 * 创建订单响应数据。
 */
public class CreateOrderResponse {
    private Long orderId;
    private Long demandId;
    private String status;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getDemandId() {
        return demandId;
    }

    public void setDemandId(Long demandId) {
        this.demandId = demandId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
