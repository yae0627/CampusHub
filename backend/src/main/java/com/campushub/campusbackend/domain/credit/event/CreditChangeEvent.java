package com.campushub.campusbackend.domain.credit.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;

/**
 * 信用分变动事件：当用户信用分发生变化时发布。
 *
 * 该事件携带变动详情，用于：
 * 1. 创建信用分变动通知（CREDIT_NOTIFICATION）
 * 2. 触发等级变更检查（CreditLevelChangeEvent）
 */
public class CreditChangeEvent extends DomainEvent {

    private final Long userId;
    private final Double delta;
    private final CreditChangeType reason;
    private final Double newScore;
    private final Long relatedId;

    /**
     * 构造信用分变动事件。
     *
     * @param userId    用户 ID
     * @param delta     变动值（正数加分，负数扣分）
     * @param reason    变动原因
     * @param newScore  变动后的信用分
     * @param relatedId 关联业务 ID（如订单 ID、纠纷 ID），可为空
     */
    public CreditChangeEvent(Long userId, Double delta, CreditChangeType reason,
                              Double newScore, Long relatedId) {
        super();
        this.userId = userId;
        this.delta = delta;
        this.reason = reason;
        this.newScore = newScore;
        this.relatedId = relatedId;
    }

    public Long getUserId() {
        return userId;
    }

    public Double getDelta() {
        return delta;
    }

    public CreditChangeType getReason() {
        return reason;
    }

    public Double getNewScore() {
        return newScore;
    }

    public Long getRelatedId() {
        return relatedId;
    }
}
