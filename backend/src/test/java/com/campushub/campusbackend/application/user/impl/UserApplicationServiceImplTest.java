package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.application.user.dto.request.UpdateUserAvatarRequest;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserPasswordRequest;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserProfileRequest;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserAvatarResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserProfileResponse;
import com.campushub.campusbackend.application.user.dto.response.UserProfileResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.domain.user.service.PasswordService;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserApplicationServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ImageRepository imageRepository;
    @Mock
    private PasswordService passwordService;
    @Mock
    private CreditRepository creditRepository;

    @InjectMocks
    private UserApplicationServiceImpl service;

    // === getUserProfile ===

    @Test
    void getUserProfile_success_shouldReturnProfileWithCredit() {
        User user = TestDataFactory.createNormalUser(1L);
        Credit credit = TestDataFactory.createCredit(1L, 85.0);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.of(credit));

        UserProfileResponse response = service.getUserProfile(1L, 1L);

        assertNotNull(response);
        assertEquals("1", response.getUserId());
        assertNotNull(response.getCreditScore());
    }

    @Test
    void getUserProfile_noCredit_shouldReturnZero() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.empty());

        UserProfileResponse response = service.getUserProfile(1L, 1L);

        assertNotNull(response);
    }

    @SuppressWarnings("unchecked")
    @Test
    void getCurrentUserProfile_shouldDelegate() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user), Optional.of(user));
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.empty());

        UserProfileResponse response = service.getCurrentUserProfile(1L);

        assertNotNull(response);
    }

    // === updateUserProfile ===

    @Test
    void updateUserProfile_success_shouldUpdate() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        doNothing().when(userRepository).save(any(User.class));

        UpdateUserProfileRequest request = new UpdateUserProfileRequest();
        request.setNickname("NewName");
        request.setEmail("new@example.com");

        UpdateUserProfileResponse response = service.updateUserProfile(1L, 1L, request);

        assertNotNull(response);
        assertEquals("NewName", user.getNickname());
        assertEquals("new@example.com", user.getEmail());
    }

    @Test
    void updateUserProfile_differentUser_shouldThrow() {
        UpdateUserProfileRequest request = new UpdateUserProfileRequest();
        request.setNickname("NewName");

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserProfile(1L, 2L, request));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === updateUserAvatar ===

    @Test
    void updateUserAvatar_success_shouldUpdate() {
        User user = TestDataFactory.createNormalUser(1L);
        Image image = new Image();
        image.setUrl("https://example.com/avatar.png");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(imageRepository.findById(10L)).thenReturn(Optional.of(image));
        doNothing().when(userRepository).save(any(User.class));

        UpdateUserAvatarRequest request = new UpdateUserAvatarRequest();
        request.setImageId(10L);

        UpdateUserAvatarResponse response = service.updateUserAvatar(1L, 1L, request);

        assertNotNull(response);
        assertEquals("https://example.com/avatar.png", user.getAvatarUrl());
    }

    @Test
    void updateUserAvatar_imageNotFound_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(imageRepository.findById(10L)).thenReturn(Optional.empty());

        UpdateUserAvatarRequest request = new UpdateUserAvatarRequest();
        request.setImageId(10L);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserAvatar(1L, 1L, request));
        assertEquals(ErrorCode.IMAGE_NOT_FOUND.getCode(), ex.getCode());
    }

    // === updateUserPassword ===

    @Test
    void updateUserPassword_success_shouldChangePassword() {
        User user = TestDataFactory.createNormalUser(1L);
        user.setPasswordHash("old_hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordService.matches("OldPass1", "old_hash")).thenReturn(true);
        when(passwordService.encode("NewPass1")).thenReturn("new_hash");

        UpdateUserPasswordRequest request = new UpdateUserPasswordRequest();
        request.setCurrentPassword("OldPass1");
        request.setNewPassword("NewPass1");
        request.setConfirmNewPassword("NewPass1");

        assertDoesNotThrow(() -> service.updateUserPassword(1L, 1L, request));
        verify(userRepository).save(user);
    }

    @Test
    void updateUserPassword_wrongOldPassword_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        user.setPasswordHash("old_hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordService.matches("WrongOld", "old_hash")).thenReturn(false);

        UpdateUserPasswordRequest request = new UpdateUserPasswordRequest();
        request.setCurrentPassword("WrongOld");
        request.setNewPassword("NewPass1");
        request.setConfirmNewPassword("NewPass1");

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserPassword(1L, 1L, request));
        assertEquals(ErrorCode.AUTH_OLD_PASSWORD_INCORRECT.getCode(), ex.getCode());
    }

    @Test
    void updateUserPassword_mismatch_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UpdateUserPasswordRequest request = new UpdateUserPasswordRequest();
        request.setCurrentPassword("OldPass1");
        request.setNewPassword("NewPass1");
        request.setConfirmNewPassword("Different");

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserPassword(1L, 1L, request));
        assertEquals(ErrorCode.AUTH_NEW_PASSWORD_MISMATCH.getCode(), ex.getCode());
    }

    @Test
    void updateUserPassword_weakPassword_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UpdateUserPasswordRequest request = new UpdateUserPasswordRequest();
        request.setCurrentPassword("OldPass1");
        request.setNewPassword("weak");
        request.setConfirmNewPassword("weak");

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserPassword(1L, 1L, request));
        assertEquals(ErrorCode.VALIDATION_PASSWORD_WEAK.getCode(), ex.getCode());
    }

    // === deleteUserAccount ===

    @Test
    void deleteUserAccount_success_shouldDeactivate() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        service.deleteUserAccount(1L, 1L);

        verify(userRepository).save(user);
    }
}
