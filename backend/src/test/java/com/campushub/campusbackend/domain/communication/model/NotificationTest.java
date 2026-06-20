package com.campushub.campusbackend.domain.communication.model;

import com.campushub.campusbackend.domain.communication.enums.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NotificationTest {

    @Test
    void defaultConstructor_shouldInitializeDefaults() {
        Notification notification = new Notification();

        assertFalse(notification.getIsRead());
        assertNotNull(notification.getCreatedDate());
        assertNull(notification.getNotificationId());
    }

    @Test
    void create_shouldInitializeWithCorrectFields() {
        Notification notification = Notification.create(
            10L, MessageType.SYSTEM_NOTIFICATION, "Title", "Content body", 100L);

        assertEquals(10L, notification.getRecipientId());
        assertEquals(MessageType.SYSTEM_NOTIFICATION, notification.getType());
        assertEquals("Title", notification.getTitle());
        assertEquals("Content body", notification.getContent());
        assertEquals(100L, notification.getRelatedId());
        assertFalse(notification.getIsRead());
    }

    @Test
    void markAsRead_shouldSetReadTrue() {
        Notification notification = new Notification();
        notification.markAsRead();
        assertTrue(notification.getIsRead());
    }

    // === setTitle validation ===

    @Test
    void setTitle_null_shouldThrow() {
        Notification notification = new Notification();
        assertThrows(IllegalArgumentException.class, () -> notification.setTitle(null));
    }

    @Test
    void setTitle_blank_shouldThrow() {
        Notification notification = new Notification();
        assertThrows(IllegalArgumentException.class, () -> notification.setTitle("  "));
    }

    // === setContent validation ===

    @Test
    void setContent_null_shouldThrow() {
        Notification notification = new Notification();
        assertThrows(IllegalArgumentException.class, () -> notification.setContent(null));
    }

    @Test
    void setContent_blank_shouldThrow() {
        Notification notification = new Notification();
        assertThrows(IllegalArgumentException.class, () -> notification.setContent("  "));
    }

    // === setType ===

    @Test
    void setType_null_shouldThrow() {
        Notification notification = new Notification();
        assertThrows(NullPointerException.class, () -> notification.setType(null));
    }

    // === setRecipientId ===

    @Test
    void setRecipientId_null_shouldThrow() {
        Notification notification = new Notification();
        assertThrows(NullPointerException.class, () -> notification.setRecipientId(null));
    }

    // === date defaults ===

    @Test
    void setCreatedDate_null_shouldDefaultToNow() {
        Notification notification = new Notification();
        notification.setCreatedDate(null);
        assertNotNull(notification.getCreatedDate());
    }

    @Test
    void setRelatedId_shouldWork() {
        Notification notification = new Notification();
        notification.setRelatedId(42L);
        assertEquals(42L, notification.getRelatedId());

        notification.setRelatedId(null);
        assertNull(notification.getRelatedId());
    }
}
