package com.campushub.campusbackend.infrastructure.persistence.dispute.persistence;

import com.campushub.campusbackend.domain.dispute.enums.VoteType;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.DisputeJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.DisputeVoteJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.SpringDataDisputeJpaRepository;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.SpringDataDisputeVoteJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MysqlDisputeRepositoryTest {

    @Autowired
    private SpringDataDisputeJpaRepository disputeJpaRepository;
    @Autowired
    private SpringDataDisputeVoteJpaRepository disputeVoteJpaRepository;

    private Long savedDisputeId;

    @BeforeEach
    void setUp() {
        DisputeJpaEntity entity = new DisputeJpaEntity();
        entity.setOrderId(100L);
        entity.setComplainantId(10L);
        entity.setRespondentId(20L);
        entity.setReason("Test dispute");
        entity.setStatus(com.campushub.campusbackend.domain.dispute.enums.DisputeStatus.OPEN);
        entity.setSupportingCount(0);
        entity.setOpposingCount(0);
        entity.setCreatedDate(LocalDateTime.now());
        entity.setVersion(0L);
        DisputeJpaEntity saved = disputeJpaRepository.save(entity);
        savedDisputeId = saved.getDisputeId();
    }

    @Test
    void save_shouldPersistWithId() {
        assertNotNull(savedDisputeId);
    }

    @Test
    void findById_existing_shouldReturn() {
        Optional<DisputeJpaEntity> result = disputeJpaRepository.findById(savedDisputeId);
        assertTrue(result.isPresent());
    }

    @Test
    void findByOrderId_existing_shouldReturn() {
        Optional<DisputeJpaEntity> result = disputeJpaRepository.findByOrderId(100L);
        assertTrue(result.isPresent());
    }

    @Test
    void existsByOrderId_shouldReturnTrue() {
        assertTrue(disputeJpaRepository.existsByOrderId(100L));
        assertFalse(disputeJpaRepository.existsByOrderId(999L));
    }

    @Test
    void findByUserId_shouldReturnPaginated() {
        var page = disputeJpaRepository.findByUserId(10L, PageRequest.of(0, 10));
        assertFalse(page.getContent().isEmpty());
    }

    @Test
    void findAll_shouldReturnPaginated() {
        var page = disputeJpaRepository.findAllByOrderByCreatedDateDesc(PageRequest.of(0, 10));
        assertFalse(page.getContent().isEmpty());
    }

    @Test
    void disputeVote_saveAndFind_shouldWork() {
        DisputeVoteJpaEntity vote = new DisputeVoteJpaEntity();
        vote.setDisputeId(savedDisputeId);
        vote.setVoterId(30L);
        vote.setVoteType(VoteType.SUPPORT);
        vote.setCreatedDate(java.time.LocalDateTime.now());
        vote.setVersion(0L);
        disputeVoteJpaRepository.save(vote);

        Optional<DisputeVoteJpaEntity> found = disputeVoteJpaRepository
            .findByDisputeIdAndVoterId(savedDisputeId, 30L);

        assertTrue(found.isPresent());
        assertEquals(VoteType.SUPPORT, found.get().getVoteType());
    }

    @Test
    void disputeVote_delete_shouldWork() {
        DisputeVoteJpaEntity vote = new DisputeVoteJpaEntity();
        vote.setDisputeId(savedDisputeId);
        vote.setVoterId(30L);
        vote.setVoteType(VoteType.SUPPORT);
        vote.setCreatedDate(java.time.LocalDateTime.now());
        vote.setVersion(0L);
        disputeVoteJpaRepository.save(vote);

        disputeVoteJpaRepository.deleteByDisputeIdAndVoterId(savedDisputeId, 30L);

        assertFalse(disputeVoteJpaRepository.existsByDisputeIdAndVoterId(savedDisputeId, 30L));
    }

    @Test
    void disputeVote_countByType_shouldWork() {
        DisputeVoteJpaEntity v1 = new DisputeVoteJpaEntity();
        v1.setDisputeId(savedDisputeId); v1.setVoterId(30L);
        v1.setVoteType(VoteType.SUPPORT); v1.setCreatedDate(java.time.LocalDateTime.now()); v1.setVersion(0L);
        disputeVoteJpaRepository.save(v1);

        DisputeVoteJpaEntity v2 = new DisputeVoteJpaEntity();
        v2.setDisputeId(savedDisputeId); v2.setVoterId(40L);
        v2.setVoteType(VoteType.OPPOSE); v2.setCreatedDate(java.time.LocalDateTime.now()); v2.setVersion(0L);
        disputeVoteJpaRepository.save(v2);

        long supportCount = disputeVoteJpaRepository.countByDisputeIdAndVoteType(
            savedDisputeId, VoteType.SUPPORT);
        long opposeCount = disputeVoteJpaRepository.countByDisputeIdAndVoteType(
            savedDisputeId, VoteType.OPPOSE);

        assertEquals(1, supportCount);
        assertEquals(1, opposeCount);
    }
}
