package com.campushub.campusbackend.application.notification.impl;

import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;
import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationApplicationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private NotificationApplicationServiceImpl service;

    @Test
    void getNotifications_shouldReturnList() {
        Notification notif = Notification.create(10L, MessageType.SYSTEM_NOTIFICATION, "Title", "Content", null);
        notif.setNotificationId(1L);
        when(notificationRepository.findByRecipientId(eq(10L), isNull(), isNull(), eq(1), eq(50)))
            .thenReturn(List.of(notif));

        var result = service.getNotifications(10L, null, null);

        assertFalse(result.isEmpty());
        assertEquals(1L, result.get(0).getNotificationId());
        assertEquals("Title", result.get(0).getTitle());
    }

    @Test
    void getNotifications_withTypeFilter_shouldParseType() {
        when(notificationRepository.findByRecipientId(eq(10L), eq(MessageType.ORDER_NOTIFICATION), isNull(), eq(1), eq(50)))
            .thenReturn(List.of());

        var result = service.getNotifications(10L, "ORDER_NOTIFICATION", null);

        assertTrue(result.isEmpty());
    }

    @Test
    void markAsRead_success_shouldUpdate() {
        when(notificationRepository.existsById(1L)).thenReturn(true);
        when(notificationRepository.markAsRead(1L, 10L)).thenReturn(1);
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.markAsRead(1L, 10L));
    }

    @Test
    void markAsRead_notFound_shouldThrow() {
        when(notificationRepository.existsById(1L)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.markAsRead(1L, 10L));
        assertEquals(ErrorCode.NOTIFICATION_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void markAsRead_accessDenied_shouldThrow() {
        when(notificationRepository.existsById(1L)).thenReturn(true);
        when(notificationRepository.markAsRead(1L, 10L)).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.markAsRead(1L, 10L));
    }

    @Test
    void markAllAsRead_shouldUpdateAll() {
        when(notificationRepository.markAllAsRead(10L)).thenReturn(5);
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.markAllAsRead(10L));
    }

    @Test
    void getUnreadCount_shouldReturnCount() {
        when(notificationRepository.countUnreadByRecipientId(10L)).thenReturn(3);

        UnreadCountResponse response = service.getUnreadCount(10L);

        assertEquals(3, response.getUnreadCount());
    }
}
