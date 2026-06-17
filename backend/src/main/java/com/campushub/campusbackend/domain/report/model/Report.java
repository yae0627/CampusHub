package com.campushub.campusbackend.domain.report.model;

import com.campushub.campusbackend.domain.report.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.report.enums.ReportStatus;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 举报领域实体。
 */
public class Report {

    private Long reportId;
    private Long reporterId;
    private ReportTargetType targetType;
    private Long targetId;
    private String reason;
    private List<Long> images;
    private ReportStatus status;
    private AdjudicateDecision decision;
    private String adjudicateReason;
    private Long handlerId;
    private LocalDateTime createdDate;
    private LocalDateTime handledDate;

    public Report() {
        this.status = ReportStatus.PENDING;
        this.images = new ArrayList<>();
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 创建举报。
     *
     * @param reporterId 举报人ID
     * @param targetType 目标类型
     * @param targetId   目标ID
     * @param reason     举报原因
     * @param images     举证图片ID列表
     * @return 新创建的举报
     */
    public static Report createReport(Long reporterId, ReportTargetType targetType,
                                       Long targetId, String reason, List<Long> images) {
        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(reason);
        if (images != null) {
            report.setImages(images);
        }
        return report;
    }

    /**
     * 裁定举报。
     *
     * @param decision 裁定结果
     * @param reason   裁定理由
     * @param handlerId 处理人ID
     * @throws IllegalStateException 如果举报状态不是 PENDING
     */
    public void adjudicate(AdjudicateDecision decision, String reason, Long handlerId) {
        if (this.status != ReportStatus.PENDING) {
            throw new IllegalStateException("只有待处理(PENDING)的举报才能裁定，当前状态：" + this.status);
        }
        Objects.requireNonNull(decision, "decision cannot be null");
        this.decision = decision;
        this.adjudicateReason = reason;
        this.handlerId = handlerId;
        this.handledDate = LocalDateTime.now();
        this.status = decision == AdjudicateDecision.EXECUTE ? ReportStatus.APPROVED : ReportStatus.DISMISSED;
    }

    // Getters and Setters

    public Long getReportId() {
        return reportId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
    }

    public Long getReporterId() {
        return reporterId;
    }

    public void setReporterId(Long reporterId) {
        this.reporterId = Objects.requireNonNull(reporterId, "reporterId cannot be null");
    }

    public ReportTargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(ReportTargetType targetType) {
        this.targetType = Objects.requireNonNull(targetType, "targetType cannot be null");
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = Objects.requireNonNull(targetId, "targetId cannot be null");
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
        this.images = images != null ? images : new ArrayList<>();
    }

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status == null ? ReportStatus.PENDING : status;
    }

    public AdjudicateDecision getDecision() {
        return decision;
    }

    public void setDecision(AdjudicateDecision decision) {
        this.decision = decision;
    }

    public String getAdjudicateReason() {
        return adjudicateReason;
    }

    public void setAdjudicateReason(String adjudicateReason) {
        this.adjudicateReason = adjudicateReason;
    }

    public Long getHandlerId() {
        return handlerId;
    }

    public void setHandlerId(Long handlerId) {
        this.handlerId = handlerId;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public LocalDateTime getHandledDate() {
        return handledDate;
    }

    public void setHandledDate(LocalDateTime handledDate) {
        this.handledDate = handledDate;
    }
}
