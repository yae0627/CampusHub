package com.campushub.campusbackend.model.order;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态机枚举
 */
@Getter
@AllArgsConstructor
public enum OrderStatus {
    CREATED("已创建，待接单"),
    PENDING_ACCEPT("已申请接单，待需求方确认"),
    IN_PROGRESS("进行中"),
    COMPLETED("已完成"),
    CANCELED("已取消"),
    DISPUTE("纠纷中");

    private final String description;
}