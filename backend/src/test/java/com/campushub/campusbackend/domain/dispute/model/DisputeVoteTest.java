package com.campushub.campusbackend.domain.dispute.model;

import com.campushub.campusbackend.domain.dispute.enums.VoteType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DisputeVoteTest {

    @Test
    void defaultConstructor_shouldInitialize() {
        DisputeVote vote = new DisputeVote();
        assertNull(vote.getVoteId());
        assertNull(vote.getDisputeId());
        assertNull(vote.getVoterId());
        assertNull(vote.getVoteType());
        assertNull(vote.getCreatedDate());
        assertNull(vote.getVersion());
    }

    @Test
    void parameterizedConstructor_shouldInitializeFields() {
        DisputeVote vote = new DisputeVote(100L, 10L, VoteType.SUPPORT);

        assertEquals(100L, vote.getDisputeId());
        assertEquals(10L, vote.getVoterId());
        assertEquals(VoteType.SUPPORT, vote.getVoteType());
        assertEquals(0L, vote.getVersion());
        assertNotNull(vote.getCreatedDate());
    }

    @Test
    void updateVoteType_shouldChangeTypeAndUpdateDate() {
        DisputeVote vote = new DisputeVote(100L, 10L, VoteType.SUPPORT);
        vote.updateVoteType(VoteType.OPPOSE);

        assertEquals(VoteType.OPPOSE, vote.getVoteType());
        assertNotNull(vote.getCreatedDate());
    }
}
