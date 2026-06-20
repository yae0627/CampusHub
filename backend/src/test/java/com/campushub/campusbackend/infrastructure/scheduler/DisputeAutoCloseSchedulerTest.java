package com.campushub.campusbackend.infrastructure.scheduler;

import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.DisputeStatus;
import com.campushub.campusbackend.domain.dispute.model.Dispute;
import com.campushub.campusbackend.domain.dispute.repository.DisputeRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DisputeAutoCloseSchedulerTest {

    @Mock
    private DisputeRepository disputeRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private DisputeAutoCloseScheduler scheduler;

    @Test
    void autoCloseExpiredDisputes_noExpired_shouldDoNothing() {
        Page<Dispute> emptyPage = new PageImpl<>(List.of());
        when(disputeRepository.findExpiredOpen(any(), any())).thenReturn(emptyPage);
        when(disputeRepository.findExpiredProcessing(any(), any())).thenReturn(emptyPage);

        scheduler.autoCloseExpiredDisputes();

        verify(disputeRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void autoCloseExpiredDisputes_expiredOpen_shouldTransition() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setDisputeId(1L);
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(8));

        Page<Dispute> pageWithOpen = new PageImpl<>(List.of(dispute));
        Page<Dispute> emptyPage = new PageImpl<>(List.of());

        when(disputeRepository.findExpiredOpen(any(), any())).thenReturn(pageWithOpen);
        when(disputeRepository.findExpiredProcessing(any(), any())).thenReturn(emptyPage);
        doAnswer(inv -> null).when(disputeRepository).save(any(Dispute.class));
        doNothing().when(eventPublisher).publish(any());

        scheduler.autoCloseExpiredDisputes();

        assertEquals(DisputeStatus.PROCESSING, dispute.getStatus());
        verify(disputeRepository).save(dispute);
        verify(eventPublisher).publish(any());
    }

    @Test
    void autoCloseExpiredDisputes_expiredProcessing_shouldResolve() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setDisputeId(1L);
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(11));
        dispute.startProcessing();
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(11));

        Page<Dispute> emptyPage = new PageImpl<>(List.of());
        Page<Dispute> pageWithProcessing = new PageImpl<>(List.of(dispute));

        when(disputeRepository.findExpiredOpen(any(), any())).thenReturn(emptyPage);
        when(disputeRepository.findExpiredProcessing(any(), any())).thenReturn(pageWithProcessing);
        doAnswer(inv -> null).when(disputeRepository).save(any(Dispute.class));
        doNothing().when(eventPublisher).publish(any());

        scheduler.autoCloseExpiredDisputes();

        assertEquals(DisputeStatus.RESOLVED, dispute.getStatus());
        assertEquals(AdjudicateDecision.EXECUTE, dispute.getDecision());
        verify(disputeRepository).save(dispute);
        verify(eventPublisher).publish(any());
    }
}
