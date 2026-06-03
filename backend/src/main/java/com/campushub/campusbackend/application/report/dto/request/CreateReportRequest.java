package com.campushub.campusbackend.application.report.dto.request;

import java.util.List;

/**
 * 创建举报请求。
 */
public class CreateReportRequest {
    private String targetType;
    private Long targetId;
    private String reason;
    private List<Long> images;

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<Long> getImages() {
        return images;
    }

    public void setImages(List<Long> images) {
        this.images = images;
    }
}
