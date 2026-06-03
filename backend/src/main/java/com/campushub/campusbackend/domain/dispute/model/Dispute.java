package com.campushub.campusbackend.domain.dispute.model;

import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.DisputeStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Dispute 领域模型：记录订单纠纷投诉，支持公众投票（支持/反对计数），
 * 支持附带多张证据图片，由管理员最终裁定（RESOLVED/REJECTED）。
 *
 * 约束条件：
 * - 同一订单同时只能有一个进行中的纠纷
 * - 只有订单参与方（发布方/接单方）可以发起纠纷
 * - 纠纷状态为 OPEN 时才能投票
 * - 纠纷参与方不能投票
 */
public class Dispute {

    private Long disputeId;
    private Long orderId;
    private Long complainantId;
    private Long respondentId;
    private String reason;
    private String resolution;
    private AdjudicateDecision decision;
    private String adjudicateReason;
    private DisputeStatus status;
    private List<Long> images;
    private int supportingCount;
    private int opposingCount;
    private LocalDateTime createdDate;
    private LocalDateTime resolvedDate;

    public Dispute() {
    }

    /**
     * 创建纠纷投诉。
     *
     * @param orderId 订单 ID
     * @param complainantId 投诉人 ID
     * @param respondentId 被投诉人 ID
     * @param reason 投诉原因
     * @param images 举证图片 ID 列表
     */
    public Dispute(Long orderId, Long complainantId, Long respondentId,
                   String reason, List<Long> images) {
        this.orderId = orderId;
        this.complainantId = complainantId;
        this.respondentId = respondentId;
        this.reason = reason;
        this.images = images;
        this.status = DisputeStatus.OPEN;
        this.supportingCount = 0;
        this.opposingCount = 0;
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 支持投诉方，支持票数 +1。
     */
    public void supportDispute() {
        this.supportingCount++;
    }

    /**
     * 反对投诉方，反对票数 +1。
     */
    public void opposeDispute() {
        this.opposingCount++;
    }

    /**
     * 撤销支持投票。
     */
    public void revokeSupport() {
        if (this.supportingCount > 0) {
            this.supportingCount--;
        }
    }

    /**
     * 撤销反对投票。
     */
    public void revokeOppose() {
        if (this.opposingCount > 0) {
            this.opposingCount--;
        }
    }

    /**
     * 管理员裁定纠纷。
     *
     * @param decision 裁定结果
     * @param reason   裁定理由
     * @throws IllegalStateException 如果纠纷不在投票阶段
     */
    public void adjudicate(AdjudicateDecision decision, String reason) {
        if (this.status != DisputeStatus.OPEN) {
            throw new IllegalStateException("只有投票中(OPEN)的纠纷才能裁定，当前状态：" + this.status);
        }
        Objects.requireNonNull(decision, "decision cannot be null");
        this.decision = decision;
        this.adjudicateReason = reason;
        this.resolution = reason;
        this.resolvedDate = LocalDateTime.now();
        this.status = decision == AdjudicateDecision.EXECUTE ? DisputeStatus.RESOLVED : DisputeStatus.REJECTED;
    }

    /**
     * 管理员解决纠纷。
     *
     * @param resolution 裁定结论
     * @deprecated 使用 {@link #adjudicate(AdjudicateDecision, String)} 替代
     */
    @Deprecated
    public void resolveDispute(String resolution) {
        this.status = DisputeStatus.RESOLVED;
        this.resolution = resolution;
        this.resolvedDate = LocalDateTime.now();
    }

    /**
     * 管理员驳回纠纷。
     *
     * @param resolution 驳回理由
     * @deprecated 使用 {@link #adjudicate(AdjudicateDecision, String)} 替代
     */
    @Deprecated
    public void rejectDispute(String resolution) {
        this.status = DisputeStatus.REJECTED;
        this.resolution = resolution;
        this.resolvedDate = LocalDateTime.now();
    }

    /**
     * 管理员开始处理纠纷。
     */
    public void startProcessing() {
        this.status = DisputeStatus.PROCESSING;
    }

    /**
     * 判断纠纷是否在投票阶段。
     */
    public boolean isOpen() {
        return this.status == DisputeStatus.OPEN;
    }

    /**
     * 判断用户是否为纠纷当事人。
     */
    public boolean isParty(Long userId) {
        return userId != null && (userId.equals(this.complainantId) || userId.equals(this.respondentId));
    }

    // ---------- Getters / Setters ----------

    public Long getDisputeId() {
        return disputeId;
    }

    public void setDisputeId(Long disputeId) {
        this.disputeId = disputeId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getComplainantId() {
        return complainantId;
    }

    public void setComplainantId(Long complainantId) {
        this.complainantId = complainantId;
    }

    public Long getRespondentId() {
        return respondentId;
    }

    public void setRespondentId(Long respondentId) {
        this.respondentId = respondentId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getResolution() {
        return resolution;
    }

    public void setResolution(String resolution) {
        this.resolution = resolution;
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

    public DisputeStatus getStatus() {
        return status;
    }

    public void setStatus(DisputeStatus status) {
        this.status = status;
    }

    public List<Long> getImages() {
        return images;
    }

    public void setImages(List<Long> images) {
        this.images = images;
    }

    public int getSupportingCount() {
        return supportingCount;
    }

    public void setSupportingCount(int supportingCount) {
        this.supportingCount = supportingCount;
    }

    public int getOpposingCount() {
        return opposingCount;
    }

    public void setOpposingCount(int opposingCount) {
        this.opposingCount = opposingCount;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getResolvedDate() {
        return resolvedDate;
    }

    public void setResolvedDate(LocalDateTime resolvedDate) {
        this.resolvedDate = resolvedDate;
    }
}
