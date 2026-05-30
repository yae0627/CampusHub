package com.campushub.campusbackend.domain.order.enums;

/**
 * 订单状态。
 */
public enum OrderStatus {
    /** 进行中。 */
    IN_PROGRESS,
    /** 待评价。 */
    PENDING_REVIEW,
    /** 已完成。 */
    COMPLETED,
    /** 已取消。 */
    CANCELED,
    /** 纠纷中。 */
    IN_DISPUTE
}
