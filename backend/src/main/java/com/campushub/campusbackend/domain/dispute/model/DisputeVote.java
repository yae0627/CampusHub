package com.campushub.campusbackend.domain.dispute.model;

import com.campushub.campusbackend.domain.dispute.enums.VoteType;
import java.time.LocalDateTime;

/**
 * DisputeVote 领域模型：记录用户对纠纷的投票（支持/反对）。
 *
 * 约束条件：
 * - 同一用户对同一纠纷只能投一次票（覆盖式投票）
 * - 纠纷状态为 OPEN 时才能投票
 * - 纠纷当事人不能投票
 */
public class DisputeVote {

    private Long voteId;
    private Long disputeId;
    private Long voterId;
    private VoteType voteType;
    private LocalDateTime createdDate;
    private Long version;

    public DisputeVote() {
    }

    /**
     * 创建投票记录。
     *
     * @param disputeId 纠纷 ID
     * @param voterId 投票人 ID
     * @param voteType 投票类型
     */
    public DisputeVote(Long disputeId, Long voterId, VoteType voteType) {
        this.disputeId = disputeId;
        this.voterId = voterId;
        this.voteType = voteType;
        this.createdDate = LocalDateTime.now();
        this.version = 0L;
    }

    /**
     * 更新投票类型（覆盖式投票）。
     */
    public void updateVoteType(VoteType newVoteType) {
        this.voteType = newVoteType;
        this.createdDate = LocalDateTime.now();
    }

    // ---------- Getters / Setters ----------

    public Long getVoteId() {
        return voteId;
    }

    public void setVoteId(Long voteId) {
        this.voteId = voteId;
    }

    public Long getDisputeId() {
        return disputeId;
    }

    public void setDisputeId(Long disputeId) {
        this.disputeId = disputeId;
    }

    public Long getVoterId() {
        return voterId;
    }

    public void setVoterId(Long voterId) {
        this.voterId = voterId;
    }

    public VoteType getVoteType() {
        return voteType;
    }

    public void setVoteType(VoteType voteType) {
        this.voteType = voteType;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
