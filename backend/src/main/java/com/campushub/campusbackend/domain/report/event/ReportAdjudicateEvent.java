package com.campushub.campusbackend.domain.report.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import com.campushub.campusbackend.domain.report.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import java.time.LocalDateTime;

/**
 * 举报裁定事件：当管理员对举报进行裁定时发布。
 * 
 * 该事件携带裁定结果和被举报对象信息，用于：
 * 1. 信用分计算：被举报方如果举报成立，信用分扣除；举报人获得举报奖励
 * 2. 目标处理：根据目标类型（USER/CONTENT/COMMENT）进行相应处理
 * 
 * 举报是一种社区治理机制，通过信用分激励机制鼓励诚实举报和遏制违规行为。
 */
public class ReportAdjudicateEvent extends DomainEvent {
    private final Long reportId;
    private final Long reporterId;
    private final AdjudicateDecision decision;
    private final ReportTargetType targetType;
    private final Long targetId;
    private final Long handlerId;
    private final LocalDateTime handledDate;

    /**
     * 构造举报裁定事件。
     *
     * @param reportId     举报ID
     * @param reporterId   举报人ID
     * @param decision     裁定结果（EXECUTE：举报成立 / REJECT：举报驳回）
     * @param targetType   被举报目标类型（USER/CONTENT/COMMENT）
     * @param targetId     被举报目标ID
     * @param handlerId    处理人（管理员）ID
     * @param handledDate  裁定时间
     */
    public ReportAdjudicateEvent(Long reportId, Long reporterId, AdjudicateDecision decision,
                                 ReportTargetType targetType, Long targetId, Long handlerId,
                                 LocalDateTime handledDate) {
        super();
        this.reportId = reportId;
        this.reporterId = reporterId;
        this.decision = decision;
        this.targetType = targetType;
        this.targetId = targetId;
        this.handlerId = handlerId;
        this.handledDate = handledDate;
    }

    public Long getReportId() {
        return reportId;
    }

    public Long getReporterId() {
        return reporterId;
    }

    public AdjudicateDecision getDecision() {
        return decision;
    }

    public ReportTargetType getTargetType() {
        return targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public Long getHandlerId() {
        return handlerId;
    }

    public LocalDateTime getHandledDate() {
        return handledDate;
    }

    /**
     * 判断举报是否成立。
     *
     * @return true 表示举报被采纳，false 表示举报被驳回
     */
    public boolean isExecuted() {
        return decision == AdjudicateDecision.EXECUTE;
    }
}
