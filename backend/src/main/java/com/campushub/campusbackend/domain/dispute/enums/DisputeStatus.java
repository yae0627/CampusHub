package com.campushub.campusbackend.domain.dispute.enums;

/**
 * 纠纷状态枚举。
 * OPEN: 投票中，允许公众投票
 * PROCESSING: 处理中，管理员介入裁定
 * RESOLVED: 已解决，投诉有效
 * REJECTED: 已驳回，投诉无效
 */
public enum DisputeStatus {
    OPEN("投票中"),
    PROCESSING("处理中"),
    RESOLVED("已解决"),
    REJECTED("已驳回");

    private final String description;

    DisputeStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
