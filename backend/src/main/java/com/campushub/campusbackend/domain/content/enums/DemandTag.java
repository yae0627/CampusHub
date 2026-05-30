package com.campushub.campusbackend.domain.content.enums;

/**
 * 需求内容标签枚举。
 */
public enum DemandTag {
    /** 帮忙跑腿 */
    HELP_ERRAND("帮忙跑腿"),
    /** 失物招领 */
    LOST_FOUND("失物招领"),
    /** 二手交易 */
    SECOND_HAND_TRADE("二手交易");

    private final String displayName;

    DemandTag(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
