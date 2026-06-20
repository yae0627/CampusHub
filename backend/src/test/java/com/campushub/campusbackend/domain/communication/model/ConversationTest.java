package com.campushub.campusbackend.domain.communication.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConversationTest {

    @Test
    void defaultConstructor_shouldInitializeDefaults() {
        Conversation conversation = new Conversation();

        assertNull(conversation.getConversationId());
        assertNull(conversation.getUserId1());
        assertNull(conversation.getUserId2());
        assertNotNull(conversation.getCreatedDate());
        assertNotNull(conversation.getUpdatedDate());
    }

    @Test
    void create_shouldOrderUsersAscending() {
        Conversation c1 = Conversation.create(10L, 20L);
        assertEquals(10L, c1.getUserId1());
        assertEquals(20L, c1.getUserId2());

        Conversation c2 = Conversation.create(20L, 10L);
        assertEquals(10L, c2.getUserId1());
        assertEquals(20L, c2.getUserId2());
    }

    @Test
    void create_sameUsers_shouldWork() {
        Conversation c = Conversation.create(10L, 10L);
        assertEquals(10L, c.getUserId1());
        assertEquals(10L, c.getUserId2());
    }

    // === hasParticipant ===

    @Test
    void hasParticipant_user1_shouldReturnTrue() {
        Conversation c = Conversation.create(10L, 20L);
        assertTrue(c.hasParticipant(10L));
    }

    @Test
    void hasParticipant_user2_shouldReturnTrue() {
        Conversation c = Conversation.create(10L, 20L);
        assertTrue(c.hasParticipant(20L));
    }

    @Test
    void hasParticipant_nonParticipant_shouldReturnFalse() {
        Conversation c = Conversation.create(10L, 20L);
        assertFalse(c.hasParticipant(30L));
    }

    @Test
    void hasParticipant_null_shouldReturnFalse() {
        Conversation c = Conversation.create(10L, 20L);
        assertFalse(c.hasParticipant(null));
    }

    // === getOtherParticipantId ===

    @Test
    void getOtherParticipantId_asUser1_shouldReturnUser2() {
        Conversation c = Conversation.create(10L, 20L);
        assertEquals(20L, c.getOtherParticipantId(10L));
    }

    @Test
    void getOtherParticipantId_asUser2_shouldReturnUser1() {
        Conversation c = Conversation.create(10L, 20L);
        assertEquals(10L, c.getOtherParticipantId(20L));
    }

    @Test
    void getOtherParticipantId_nonParticipant_shouldReturnNull() {
        Conversation c = Conversation.create(10L, 20L);
        assertNull(c.getOtherParticipantId(30L));
    }

    @Test
    void getOtherParticipantId_null_shouldReturnNull() {
        Conversation c = Conversation.create(10L, 20L);
        assertNull(c.getOtherParticipantId(null));
    }

    // === setters ===

    @Test
    void setUserId1_null_shouldThrow() {
        Conversation c = new Conversation();
        assertThrows(NullPointerException.class, () -> c.setUserId1(null));
    }

    @Test
    void setUserId2_null_shouldThrow() {
        Conversation c = new Conversation();
        assertThrows(NullPointerException.class, () -> c.setUserId2(null));
    }

    @Test
    void setCreatedDate_null_shouldDefaultToNow() {
        Conversation c = new Conversation();
        c.setCreatedDate(null);
        assertNotNull(c.getCreatedDate());
    }

    @Test
    void setUpdatedDate_null_shouldDefaultToNow() {
        Conversation c = new Conversation();
        c.setUpdatedDate(null);
        assertNotNull(c.getUpdatedDate());
    }
}
