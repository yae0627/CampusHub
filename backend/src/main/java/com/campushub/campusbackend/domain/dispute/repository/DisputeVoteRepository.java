package com.campushub.campusbackend.domain.dispute.repository;

import com.campushub.campusbackend.domain.dispute.model.DisputeVote;
import java.util.Optional;

/**
 * 纠纷投票仓储接口，定义纠纷投票的持久化契约。
 */
public interface DisputeVoteRepository {

    /**
     * 按纠纷 ID 和投票人 ID 查询投票记录。
     *
     * @param disputeId 纠纷 ID
     * @param voterId 投票人 ID
     * @return 投票记录，不存在时返回空
     */
    Optional<DisputeVote> findByDisputeIdAndVoterId(Long disputeId, Long voterId);

    /**
     * 检查是否已存在投票记录。
     *
     * @param disputeId 纠纷 ID
     * @param voterId 投票人 ID
     * @return true 表示已投票
     */
    boolean existsByDisputeIdAndVoterId(Long disputeId, Long voterId);

    /**
     * 保存投票记录（新建或覆盖）。
     *
     * @param vote 投票记录
     */
    void save(DisputeVote vote);

    /**
     * 删除投票记录。
     *
     * @param disputeId 纠纷 ID
     * @param voterId 投票人 ID
     */
    void deleteByDisputeIdAndVoterId(Long disputeId, Long voterId);

    /**
     * 统计纠纷的支持票数。
     *
     * @param disputeId 纠纷 ID
     * @return 票数
     */
    long countByDisputeIdAndVoteType(Long disputeId, String voteType);
}
