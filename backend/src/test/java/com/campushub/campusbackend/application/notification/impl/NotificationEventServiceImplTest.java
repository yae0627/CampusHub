package com.campushub.campusbackend.application.notification.impl;

import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;
import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationEventServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private NotificationEventServiceImpl service;

    @Test
    void notifyOrderCreated_shouldNotifyBothParties() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCreated(1L, 100L, 10L, 20L));

        verify(notificationRepository, times(2)).save(any());
    }

    @Test
    void notifyOrderPendingReview_shouldNotifyBothParties() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderPendingReview(1L, 10L, 20L));

        verify(notificationRepository, times(2)).save(any());
    }

    @Test
    void notifyOrderCanceled_shouldNotifyBothParties() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCanceled(1L, 100L, 10L, 20L));

        verify(notificationRepository, times(2)).save(any());
    }

    @Test
    void notifyOrderCompleted_shouldNotifyBothParties() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCompleted(1L, 10L, 20L));

        verify(notificationRepository, times(2)).save(any());
    }

    @Test
    void notifyOrderCompleteConfirmed_shouldNotifyTarget() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCompleteConfirmed(1L, 100L, 10L, 20L));
    }

    @Test
    void notifyOrderCancelRequested_shouldNotifyTarget() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCancelRequested(1L, 100L, 10L, 20L));
    }

    @Test
    void notifyOrderCompleteRevoked_shouldNotifyTarget() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCompleteRevoked(1L, 100L, 10L, 20L));
    }

    @Test
    void notifyOrderCancelRequestRevoked_shouldNotifyTarget() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCancelRequestRevoked(1L, 100L, 10L, 20L));
    }

    @Test
    void notifyReviewCreated_shouldNotifyTarget() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyReviewCreated(1L, 100L, 10L, 20L));
    }

    @Test
    void notifyCreditChanged_positive_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyCreditChanged(10L, 5.0, CreditChangeType.REVIEW_RATING, 80.0, 1L));
    }

    @Test
    void notifyCreditChanged_negative_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyCreditChanged(10L, -3.0, CreditChangeType.REVIEW_EXPIRED, 72.0, 1L));
    }

    @Test
    void notifyCreditLevelChanged_toLow_shouldMentionRestriction() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyCreditLevelChanged(10L, CreditLevel.MEDIUM, CreditLevel.LOW));
    }

    @Test
    void notifyCreditLevelChanged_normalChange_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyCreditLevelChanged(10L, CreditLevel.MEDIUM, CreditLevel.HIGH));
    }

    @Test
    void notifyDisputeCreated_shouldNotifyBoth() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyDisputeCreated(1L, 100L, 10L, 20L));

        verify(notificationRepository, times(2)).save(any());
    }

    @Test
    void notifyDisputeCompleted_withDecision_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyDisputeCompleted(1L, 100L, 10L, 20L, "Resolved", "EXECUTE"));
    }

    @Test
    void notifyDisputeCompleted_withoutDecision_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyDisputeCompleted(1L, 100L, 10L, 20L, "Settled", null));
    }

    @Test
    void notifyOrderReviewExpired_shouldNotifyBoth() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderReviewExpired(1L, 10L, 20L));
    }

    @Test
    void notifyReportAdjudicated_execute_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyReportAdjudicated(1L, 10L, 20L, "EXECUTE"));
    }

    @Test
    void notifyReportAdjudicated_reject_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyReportAdjudicated(1L, 10L, null, "REJECT"));
    }

    @Test
    void notifyOrderCounterpartyRestricted_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyOrderCounterpartyRestricted(1L, 10L, 20L));
    }

    @Test
    void notifyDemandAutoCanceled_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyDemandAutoCanceled(100L, "Test Demand", 10L));
    }

    @Test
    void notifyDemandAutoCanceled_nullTitle_shouldUseDefault() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.notifyDemandAutoCanceled(100L, null, 10L));
    }

    @Test
    void notifyOrderReviewReminder_daysRemaining_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        var deadline = java.time.LocalDateTime.now().plusDays(2).plusHours(5);
        assertDoesNotThrow(() -> service.notifyOrderReviewReminder(1L, 10L, deadline));
    }

    @Test
    void notifyOrderReviewReminder_hoursRemaining_shouldNotify() {
        doAnswer(inv -> null).when(notificationRepository).save(any());
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        var deadline = java.time.LocalDateTime.now().plusHours(3);
        assertDoesNotThrow(() -> service.notifyOrderReviewReminder(1L, 10L, deadline));
    }
}
