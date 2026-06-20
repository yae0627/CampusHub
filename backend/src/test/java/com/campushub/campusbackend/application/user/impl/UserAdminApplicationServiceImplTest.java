package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.application.user.dto.request.AdminUserListQuery;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserStatusRequest;
import com.campushub.campusbackend.application.user.dto.response.AdminUserDetailResponse;
import com.campushub.campusbackend.application.user.dto.response.AdminUserPageResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserStatusResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserAdminApplicationServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private UserAdminApplicationServiceImpl service;

    // === listUsers ===

    @Test
    void listUsers_success_shouldReturnPaginated() {
        User admin = TestDataFactory.createAdminUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findUsers(isNull(), isNull(), eq(1), eq(20))).thenReturn(List.of());
        when(userRepository.countUsers(isNull(), isNull())).thenReturn(0L);

        AdminUserPageResponse response = service.listUsers(new AdminUserListQuery(), 1L);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    @Test
    void listUsers_nullQuery_shouldDefault() {
        User admin = TestDataFactory.createAdminUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findUsers(isNull(), isNull(), eq(1), eq(20))).thenReturn(List.of());
        when(userRepository.countUsers(isNull(), isNull())).thenReturn(0L);

        assertDoesNotThrow(() -> service.listUsers(null, 1L));
    }

    @Test
    void listUsers_nonAdmin_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.listUsers(new AdminUserListQuery(), 10L));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === getUserDetail ===

    @Test
    void getUserDetail_success_shouldReturnDetail() {
        User admin = TestDataFactory.createAdminUser(1L);
        User targetUser = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(10L)).thenReturn(Optional.of(targetUser));

        AdminUserDetailResponse response = service.getUserDetail(10L, 1L);

        assertNotNull(response);
        assertEquals("10", response.getUserId());
    }

    @Test
    void getUserDetail_nonAdmin_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.getUserDetail(10L, 10L));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === updateUserStatus ===

    @Test
    void updateUserStatus_success_shouldUpdate() {
        User admin = TestDataFactory.createAdminUser(1L);
        User targetUser = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(10L)).thenReturn(Optional.of(targetUser));
        doNothing().when(userRepository).save(any(User.class));

        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        request.setStatus(UserStatus.BANNED);
        request.setReason("Violation");

        UpdateUserStatusResponse response = service.updateUserStatus(10L, request, 1L);

        assertNotNull(response);
        assertEquals(UserStatus.BANNED, targetUser.getStatus());
    }

    @Test
    void updateUserStatus_nonAdmin_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserStatus(10L, request, 10L));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void updateUserStatus_nullReason_shouldThrow() {
        User admin = TestDataFactory.createAdminUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        request.setStatus(UserStatus.BANNED);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateUserStatus(10L, request, 1L));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }
}
