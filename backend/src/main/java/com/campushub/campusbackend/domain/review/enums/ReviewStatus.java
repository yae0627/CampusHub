package com.campushub.campusbackend.domain.review.enums;

/**
 * 评价状态枚举。
 * ACTIVE: 评价内容可见
 * DELETED: 评价已删除（逻辑删除，内容不可见）
 */
public enum ReviewStatus {
    ACTIVE("评价中"),
    DELETED("已删除");

    private final String description;

    ReviewStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
