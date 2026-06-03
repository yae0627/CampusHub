package com.campushub.campusbackend.domain.dispute.enums;

/**
 * 纠纷投票类型枚举。
 * SUPPORT: 支持投诉方
 * OPPOSE: 反对投诉方（支持被投诉方）
 */
public enum VoteType {
    SUPPORT("支持投诉方"),
    OPPOSE("反对投诉方");

    private final String description;

    VoteType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
