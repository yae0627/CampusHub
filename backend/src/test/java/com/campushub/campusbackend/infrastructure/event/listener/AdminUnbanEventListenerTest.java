package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.user.event.AdminPunishUserEvent;
import com.campushub.campusbackend.domain.user.event.AdminUnbanUserEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUnbanEventListenerTest {

    @Mock
    private CreditRepository creditRepository;

    @InjectMocks
    private AdminUnbanEventListener listener;

    @Test
    void onAdminUnban_shouldResetScore() {
        Credit credit = new Credit();
        credit.setUserId(10L);
        credit.setCreditScore(20.0);

        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(credit));
        doAnswer(inv -> null).when(creditRepository).save(any());

        listener.onAdminUnban(new AdminUnbanUserEvent(10L, 1L));

        assertEquals(70.0, credit.getCreditScore());
    }

    @Test
    void onAdminUnban_noCreditRecord_shouldSkip() {
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.empty());

        listener.onAdminUnban(new AdminUnbanUserEvent(10L, 1L));

        verify(creditRepository, never()).save(any());
    }

    @Test
    void onAdminPunish_existingCredit_shouldResetTo30() {
        Credit credit = new Credit();
        credit.setUserId(10L);
        credit.setCreditScore(80.0);

        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(credit));
        doAnswer(inv -> null).when(creditRepository).save(any());

        listener.onAdminPunish(new AdminPunishUserEvent(10L, 1L));

        assertEquals(30.0, credit.getCreditScore());
    }

    @Test
    void onAdminPunish_noCreditRecord_shouldCreateAndSet30() {
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.empty());
        doAnswer(inv -> null).when(creditRepository).save(any());

        listener.onAdminPunish(new AdminPunishUserEvent(10L, 1L));

        verify(creditRepository).save(any(Credit.class));
    }
}
