package com.campushub.campusbackend.domain.credit.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;

/**
 * 信用等级变更事件：当用户的信用等级发生变化时发布。
 *
 * 该事件携带用户 ID 和新旧等级信息，用于：
 * 1. 通知前端实时更新用户等级展示
 * 2. 触发等级变更相关的业务逻辑（如功能权限调整）
 */
public class CreditLevelChangeEvent extends DomainEvent {

    private final Long userId;
    private final CreditLevel oldLevel;
    private final CreditLevel newLevel;

    /**
     * 构造信用等级变更事件。
     *
     * @param userId   用户ID
     * @param oldLevel 变更前的等级
     * @param newLevel 变更后的等级
     */
    public CreditLevelChangeEvent(Long userId, CreditLevel oldLevel, CreditLevel newLevel) {
        super();
        this.userId = userId;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
    }

    public Long getUserId() {
        return userId;
    }

    public CreditLevel getOldLevel() {
        return oldLevel;
    }

    public CreditLevel getNewLevel() {
        return newLevel;
    }
}
