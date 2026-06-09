package com.campushub.campusbackend.infrastructure.persistence.dispute.persistence;

import com.campushub.campusbackend.domain.dispute.model.DisputeVote;
import com.campushub.campusbackend.domain.dispute.repository.DisputeVoteRepository;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.DisputeVoteJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.SpringDataDisputeVoteJpaRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * DisputeVote 仓储实现，基于 MySQL + JPA。
 */
@Repository
public class MysqlDisputeVoteRepository implements DisputeVoteRepository {

    private final SpringDataDisputeVoteJpaRepository jpaRepository;

    public MysqlDisputeVoteRepository(SpringDataDisputeVoteJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<DisputeVote> findByDisputeIdAndVoterId(Long disputeId, Long voterId) {
        return jpaRepository.findByDisputeIdAndVoterId(disputeId, voterId)
            .map(this::toDomain);
    }

    @Override
    public boolean existsByDisputeIdAndVoterId(Long disputeId, Long voterId) {
        return jpaRepository.existsByDisputeIdAndVoterId(disputeId, voterId);
    }

    @Override
    public void save(DisputeVote vote) {
        DisputeVoteJpaEntity entity = toEntity(vote);
        DisputeVoteJpaEntity saved = jpaRepository.save(entity);
        vote.setVoteId(saved.getVoteId());
    }

    @Override
    public void deleteByDisputeIdAndVoterId(Long disputeId, Long voterId) {
        jpaRepository.deleteByDisputeIdAndVoterId(disputeId, voterId);
    }

    @Override
    public long countByDisputeIdAndVoteType(Long disputeId, String voteType) {
        // Convert string to VoteType enum for the query
        try {
            return jpaRepository.countByDisputeIdAndVoteType(
                disputeId,
                com.campushub.campusbackend.domain.dispute.enums.VoteType.valueOf(voteType)
            );
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }

    // ---------- 映射方法 ----------

    private DisputeVote toDomain(DisputeVoteJpaEntity entity) {
        DisputeVote vote = new DisputeVote();
        vote.setVoteId(entity.getVoteId());
        vote.setDisputeId(entity.getDisputeId());
        vote.setVoterId(entity.getVoterId());
        vote.setVoteType(entity.getVoteType());
        vote.setCreatedDate(entity.getCreatedDate());
        vote.setVersion(entity.getVersion());
        return vote;
    }

    private DisputeVoteJpaEntity toEntity(DisputeVote vote) {
        DisputeVoteJpaEntity entity = new DisputeVoteJpaEntity();
        entity.setVoteId(vote.getVoteId());
        entity.setDisputeId(vote.getDisputeId());
        entity.setVoterId(vote.getVoterId());
        entity.setVoteType(vote.getVoteType());
        entity.setCreatedDate(vote.getCreatedDate());
        entity.setVersion(vote.getVersion());
        return entity;
    }
}
