package com.campushub.campusbackend.domain.content.enums;

/**
 * 资讯内容标签枚举。
 */
public enum InformationTag {
    /** 学习资料 */
    LEARNING_MATERIAL("学习资料"),
    /** 校园资讯 */
    CAMPUS_NEWS("校园资讯"),
    /** 活动通知 */
    ACTIVITY_NOTICE("活动通知");

    private final String displayName;

    InformationTag(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
