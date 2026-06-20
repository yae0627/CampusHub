package com.campushub.campusbackend.domain.communication.model;

import com.campushub.campusbackend.domain.communication.enums.MessageType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageTest {

    @Test
    void defaultConstructor_shouldInitializeDefaults() {
        Message message = new Message();

        assertEquals(MessageType.TEXT, message.getType());
        assertFalse(message.getIsRead());
        assertFalse(message.getIsRecalled());
        assertFalse(message.getIsDeletedBySender());
        assertFalse(message.getIsDeletedByReceiver());
        assertNotNull(message.getSendTime());
        assertNotNull(message.getCreatedDate());
        assertTrue(message.getImageIds().isEmpty());
    }

    @Test
    void create_shouldInitializeWithCorrectFields() {
        Message message = Message.create(1L, 10L, 20L, "Hello");

        assertEquals(1L, message.getConversationId());
        assertEquals(10L, message.getSenderId());
        assertEquals(20L, message.getReceiverId());
        assertEquals("Hello", message.getContent());
        assertEquals(MessageType.TEXT, message.getType());
        assertFalse(message.getIsRead());
    }

    @Test
    void markAsRead_shouldSetReadTrue() {
        Message message = new Message();
        message.markAsRead();
        assertTrue(message.getIsRead());
    }

    @Test
    void recall_shouldSetRecalledTrue() {
        Message message = new Message();
        message.recall();
        assertTrue(message.getIsRecalled());
    }

    @Test
    void deleteBySender_shouldSetDeletedTrue() {
        Message message = new Message();
        message.deleteBySender();
        assertTrue(message.getIsDeletedBySender());
    }

    @Test
    void deleteByReceiver_shouldSetDeletedTrue() {
        Message message = new Message();
        message.deleteByReceiver();
        assertTrue(message.getIsDeletedByReceiver());
    }

    // === isVisibleTo ===

    @Test
    void isVisibleTo_senderNotDeleted_shouldReturnTrue() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        assertTrue(message.isVisibleTo(10L));
    }

    @Test
    void isVisibleTo_senderDeleted_shouldReturnFalse() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.deleteBySender();
        assertFalse(message.isVisibleTo(10L));
    }

    @Test
    void isVisibleTo_receiverNotDeleted_shouldReturnTrue() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        assertTrue(message.isVisibleTo(20L));
    }

    @Test
    void isVisibleTo_receiverDeleted_shouldReturnFalse() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.deleteByReceiver();
        assertFalse(message.isVisibleTo(20L));
    }

    @Test
    void isVisibleTo_nonParty_shouldReturnFalse() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        assertFalse(message.isVisibleTo(30L));
    }

    @Test
    void isVisibleTo_null_shouldReturnFalse() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        assertFalse(message.isVisibleTo(null));
    }

    // === setContent validation ===

    @Test
    void setContent_nullWithNoImages_shouldThrow() {
        Message message = new Message();
        assertThrows(IllegalArgumentException.class, () -> message.setContent(null));
    }

    @Test
    void setContent_blankWithNoImages_shouldThrow() {
        Message message = new Message();
        assertThrows(IllegalArgumentException.class, () -> message.setContent("  "));
    }

    @Test
    void setContent_nullWithImages_shouldSetEmpty() {
        Message message = new Message();
        message.setImageIds(List.of(1L));
        message.setContent(null);
        assertEquals("", message.getContent());
    }

    // === setType ===

    @Test
    void setType_null_shouldDefaultToText() {
        Message message = new Message();
        message.setType(null);
        assertEquals(MessageType.TEXT, message.getType());
    }

    // === null safety for setters ===

    @Test
    void setConversationId_null_shouldThrow() {
        Message message = new Message();
        assertThrows(NullPointerException.class, () -> message.setConversationId(null));
    }

    @Test
    void setSenderId_null_shouldThrow() {
        Message message = new Message();
        assertThrows(NullPointerException.class, () -> message.setSenderId(null));
    }

    @Test
    void setReceiverId_null_shouldThrow() {
        Message message = new Message();
        assertThrows(NullPointerException.class, () -> message.setReceiverId(null));
    }

    // === sendTime / createdDate defaults ===

    @Test
    void setSendTime_null_shouldDefaultToNow() {
        Message message = new Message();
        message.setSendTime(null);
        assertNotNull(message.getSendTime());
    }

    @Test
    void setCreatedDate_null_shouldDefaultToNow() {
        Message message = new Message();
        message.setCreatedDate(null);
        assertNotNull(message.getCreatedDate());
    }

    // === imageIds ===

    @Test
    void setImageIds_null_shouldInitEmptyList() {
        Message message = new Message();
        message.setImageIds(null);
        assertNotNull(message.getImageIds());
        assertTrue(message.getImageIds().isEmpty());
    }

    @Test
    void setImageIds_shouldCopyList() {
        Message message = new Message();
        List<Long> ids = List.of(1L, 2L, 3L);
        message.setImageIds(ids);
        assertEquals(ids, message.getImageIds());
    }
}
