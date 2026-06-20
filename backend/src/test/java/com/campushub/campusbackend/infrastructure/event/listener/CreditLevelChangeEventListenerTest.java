package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.event.CreditLevelChangeEvent;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditLevelChangeEventListenerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private CreditLevelChangeEventListener listener;

    private User createUser(Identity identity) {
        User user = new User();
        user.setUserId(10L);
        user.setIdentity(identity);
        user.setStatus(UserStatus.NORMAL);
        user.setNickname("TestUser");
        return user;
    }

    @Test
    void onCreditLevelChanged_userNotFound_shouldSkip() {
        when(userRepository.findById(10L)).thenReturn(Optional.empty());

        listener.onCreditLevelChanged(new CreditLevelChangeEvent(10L, CreditLevel.MEDIUM, CreditLevel.LOW));

        verify(userRepository, never()).save(any());
    }

    @Test
    void onCreditLevelChanged_admin_shouldSkip() {
        User admin = createUser(Identity.ADMIN);
        when(userRepository.findById(10L)).thenReturn(Optional.of(admin));

        listener.onCreditLevelChanged(new CreditLevelChangeEvent(10L, CreditLevel.MEDIUM, CreditLevel.LOW));

        verify(userRepository, never()).save(any());
    }

    @Test
    void onCreditLevelChanged_sameIdentity_shouldSkip() {
        User user = createUser(Identity.NORMAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        listener.onCreditLevelChanged(new CreditLevelChangeEvent(10L, CreditLevel.MEDIUM, CreditLevel.MEDIUM));

        verify(userRepository, never()).save(any());
    }

    @Test
    void onCreditLevelChanged_toLow_shouldLockAndPunish() {
        User user = createUser(Identity.NORMAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        doNothing().when(eventPublisher).publish(any());

        listener.onCreditLevelChanged(new CreditLevelChangeEvent(10L, CreditLevel.MEDIUM, CreditLevel.LOW));

        assertEquals(UserStatus.LOCKED, user.getStatus());
        assertEquals(Identity.POOR, user.getIdentity());
        verify(userRepository).save(user);
        verify(eventPublisher).publish(any());
    }

    @Test
    void onCreditLevelChanged_fromPoorToNormal_shouldUnlock() {
        User user = createUser(Identity.POOR);
        user.setStatus(UserStatus.LOCKED);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        listener.onCreditLevelChanged(new CreditLevelChangeEvent(10L, CreditLevel.LOW, CreditLevel.MEDIUM));

        assertEquals(UserStatus.NORMAL, user.getStatus());
        assertEquals(Identity.NORMAL, user.getIdentity());
        verify(userRepository).save(user);
    }

    @Test
    void onCreditLevelChanged_toHigh_shouldUpgrade() {
        User user = createUser(Identity.NORMAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        listener.onCreditLevelChanged(new CreditLevelChangeEvent(10L, CreditLevel.MEDIUM, CreditLevel.HIGH));

        assertEquals(Identity.PREMIUM, user.getIdentity());
        verify(userRepository).save(user);
    }
}
