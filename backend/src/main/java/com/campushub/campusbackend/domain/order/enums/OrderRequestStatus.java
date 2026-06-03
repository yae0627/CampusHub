package com.campushub.campusbackend.domain.order.enums;

/**
 * 接单请求状态。
 */
public enum OrderRequestStatus {
    /** 待处理。 */
    PENDING,
    /** 已同意。 */
    APPROVED,
    /** 已拒绝。 */
    REJECTED,
    /** 已撤回。 */
    CANCELED
}
