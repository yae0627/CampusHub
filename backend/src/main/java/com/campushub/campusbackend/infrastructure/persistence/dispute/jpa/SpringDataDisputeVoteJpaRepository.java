package com.campushub.campusbackend.infrastructure.persistence.dispute.jpa;

import com.campushub.campusbackend.domain.dispute.enums.VoteType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 仓储接口，操作 DisputeVoteJpaEntity。
 */
public interface SpringDataDisputeVoteJpaRepository extends JpaRepository<DisputeVoteJpaEntity, Long> {

    /**
     * 按纠纷 ID 和投票人 ID 查询投票记录。
     */
    Optional<DisputeVoteJpaEntity> findByDisputeIdAndVoterId(Long disputeId, Long voterId);

    /**
     * 检查是否已存在投票记录。
     */
    boolean existsByDisputeIdAndVoterId(Long disputeId, Long voterId);

    /**
     * 按纠纷 ID 和投票人 ID 删除投票记录。
     */
    void deleteByDisputeIdAndVoterId(Long disputeId, Long voterId);

    /**
     * 统计纠纷的指定类型投票数。
     */
    long countByDisputeIdAndVoteType(Long disputeId, VoteType voteType);
}
