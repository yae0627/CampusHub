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
    private Long version;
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
     * 投诉方发起和解，直接结束纠纷（跳过管理员审查），不对信用分进行操作。
     *
     * @throws IllegalStateException 如果纠纷不在投票阶段
     */
    public void reconcile() {
        if (this.status != DisputeStatus.OPEN) {
            throw new IllegalStateException("只有投票中(OPEN)的纠纷才能和解，当前状态：" + this.status);
        }
        this.status = DisputeStatus.RESOLVED;
        this.resolution = "双方已达成和解";
        this.resolvedDate = LocalDateTime.now();
    }

    /**
     * 投诉方撤回纠纷，直接关闭纠纷。
     *
     * @throws IllegalStateException 如果纠纷不在投票阶段
     */
    public void withdraw() {
        if (this.status != DisputeStatus.OPEN) {
            throw new IllegalStateException("只有投票中(OPEN)的纠纷才能撤回，当前状态：" + this.status);
        }
        this.status = DisputeStatus.REJECTED;
        this.resolution = "投诉方已撤回纠纷";
        this.resolvedDate = LocalDateTime.now();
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

    /** OPEN 状态超过此天数自动转为 PROCESSING。 */
    private static final int AUTO_PROCESSING_DAYS = 7;
    /** PROCESSING 状态超过此天数自动裁定为 RESOLVED。 */
    private static final int AUTO_RESOLVE_DAYS = 3;

    /**
     * 判断纠纷是否在投票阶段。
     */
    public boolean isOpen() {
        return this.status == DisputeStatus.OPEN;
    }

    /**
     * OPEN 状态是否已超过 {@value #AUTO_PROCESSING_DAYS} 天，需要自动转入 PROCESSING。
     */
    public boolean isExpiredOpen() {
        return isOpen() && createdDate != null
            && createdDate.plusDays(AUTO_PROCESSING_DAYS).isBefore(LocalDateTime.now());
    }

    /**
     * PROCESSING 状态是否已超过 {@value #AUTO_RESOLVE_DAYS} 天（自创建起 {@value #AUTO_PROCESSING_DAYS}+{@value #AUTO_RESOLVE_DAYS} 天），
     * 需要自动裁定为 RESOLVED。
     */
    public boolean isExpiredProcessing() {
        return status == DisputeStatus.PROCESSING && createdDate != null
            && createdDate.plusDays(AUTO_PROCESSING_DAYS + AUTO_RESOLVE_DAYS).isBefore(LocalDateTime.now());
    }

    /**
     * 判断纠纷是否有待处理的自动状态流转。
     */
    public boolean needsAutoTransition() {
        return isExpiredOpen() || isExpiredProcessing();
    }

    /**
     * OPEN → PROCESSING：超过 7 天自动转入处理中。
     *
     * @throws IllegalStateException 如果纠纷不在 OPEN 状态
     */
    public void autoTransitionToProcessing() {
        if (!isOpen()) {
            throw new IllegalStateException("只有 OPEN 状态的纠纷才能自动转入 PROCESSING，当前状态：" + this.status);
        }
        this.status = DisputeStatus.PROCESSING;
        this.resolution = "系统自动处理：纠纷超过" + AUTO_PROCESSING_DAYS + "天未解决，自动转入处理中";
        this.resolvedDate = LocalDateTime.now();
    }

    /**
     * PROCESSING → RESOLVED：超过 3 天管理员未裁定，自动执行。
     *
     * @throws IllegalStateException 如果纠纷不在 PROCESSING 状态
     */
    public void autoResolve() {
        if (this.status != DisputeStatus.PROCESSING) {
            throw new IllegalStateException("只有 PROCESSING 状态的纠纷才能自动裁定，当前状态：" + this.status);
        }
        this.status = DisputeStatus.RESOLVED;
        this.decision = AdjudicateDecision.EXECUTE;
        this.resolution = "系统自动裁定：纠纷超过" + (AUTO_PROCESSING_DAYS + AUTO_RESOLVE_DAYS)
            + "天未解决，自动关闭";
        this.adjudicateReason = this.resolution;
        this.resolvedDate = LocalDateTime.now();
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

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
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
