package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.application.user.dto.request.AdminUserListQuery;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserStatusRequest;
import com.campushub.campusbackend.application.user.dto.response.AdminUserDetailResponse;
import com.campushub.campusbackend.application.user.dto.response.AdminUserListItemResponse;
import com.campushub.campusbackend.application.user.dto.response.AdminUserPageResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserStatusResponse;
import com.campushub.campusbackend.application.user.service.UserAdminApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.event.AdminPunishUserEvent;
import com.campushub.campusbackend.domain.user.event.AdminUnbanUserEvent;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * 用户管理应用服务实现。
 */
@Service
public class UserAdminApplicationServiceImpl implements UserAdminApplicationService {
    private final UserRepository userRepository;
    private final DomainEventPublisher eventPublisher;

    public UserAdminApplicationServiceImpl(UserRepository userRepository,
                                           DomainEventPublisher eventPublisher) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher cannot be null");
    }

    @Override
    public AdminUserPageResponse listUsers(AdminUserListQuery query, Long adminId) {
        requireAdmin(adminId);
        AdminUserListQuery safeQuery = query == null ? new AdminUserListQuery() : query;
        int page = safeQuery.getPage() == null || safeQuery.getPage() < 1 ? 1 : safeQuery.getPage();
        int pageSize = safeQuery.getPageSize() == null || safeQuery.getPageSize() < 1 ? 20 : safeQuery.getPageSize();
        String keyword = trimToNull(safeQuery.getKeyword());

        List<User> users = userRepository.findUsers(keyword, safeQuery.getStatus(), page, pageSize);
        long total = userRepository.countUsers(keyword, safeQuery.getStatus());

        List<AdminUserListItemResponse> items = users.stream()
            .map(this::toListItemResponse)
            .toList();

        AdminUserPageResponse response = new AdminUserPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(page);
        response.setPageSize(pageSize);
        return response;
    }

    @Override
    public AdminUserDetailResponse getUserDetail(Long userId, Long adminId) {
        requireAdmin(adminId);
        User targetUser = requireUser(userId);
        return toDetailResponse(targetUser);
    }

    @Override
    public UpdateUserStatusResponse updateUserStatus(Long userId, UpdateUserStatusRequest request, Long adminId) {
        requireAdmin(adminId);
        validateRequest(request);
        if (request.getStatus() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "status cannot be null");
        }
        String reason = trimToNull(request.getReason());
        if (reason == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "reason cannot be blank");
        }

        User targetUser = requireUser(userId);
        UserStatus oldStatus = targetUser.getStatus();
        targetUser.changeStatus(request.getStatus());
        userRepository.save(targetUser);

        // 管理员解除封禁/限制 → 信用分重置为 70
        if (isUnbanOrUnrestrict(oldStatus, request.getStatus())) {
            eventPublisher.publish(new AdminUnbanUserEvent(userId, adminId));
        }

        // 管理员封禁/限制 → 信用分重置为 30
        if (isPunish(oldStatus, request.getStatus())) {
            eventPublisher.publish(new AdminPunishUserEvent(userId, adminId));
        }

        return toUpdateStatusResponse(targetUser);
    }

    private void requireAdmin(Long adminId) {
        User adminUser = requireUser(adminId);
        if (adminUser.getIdentity() != Identity.ADMIN) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "userId cannot be null");
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
        }
    }

    private boolean isUnbanOrUnrestrict(UserStatus oldStatus, UserStatus newStatus) {
        return (oldStatus == UserStatus.BANNED || oldStatus == UserStatus.LOCKED)
            && newStatus == UserStatus.NORMAL;
    }

    private boolean isPunish(UserStatus oldStatus, UserStatus newStatus) {
        return oldStatus == UserStatus.NORMAL
            && (newStatus == UserStatus.BANNED || newStatus == UserStatus.LOCKED);
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private AdminUserListItemResponse toListItemResponse(User user) {
        AdminUserListItemResponse response = new AdminUserListItemResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setStudentId(user.getStudentId());
        response.setNickname(user.getNickname());
        response.setCampus(user.getCampus() == null ? null : user.getCampus().name());
        response.setEmail(user.getEmail());
        response.setIdentity(user.getIdentity());
        response.setStatus(user.getStatus());
        response.setRegistrationDate(user.getRegistrationDate());
        response.setLastLoginDate(user.getLastLoginDate());
        response.setUpdatedDate(user.getUpdatedDate());
        return response;
    }

    private AdminUserDetailResponse toDetailResponse(User user) {
        AdminUserDetailResponse response = new AdminUserDetailResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setStudentId(user.getStudentId());
        response.setNickname(user.getNickname());
        response.setCampus(user.getCampus() == null ? null : user.getCampus().name());
        response.setEmail(user.getEmail());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setIdentity(user.getIdentity());
        response.setStatus(user.getStatus());
        response.setRegistrationDate(user.getRegistrationDate());
        response.setLastLoginDate(user.getLastLoginDate());
        response.setUpdatedDate(user.getUpdatedDate());
        return response;
    }

    private UpdateUserStatusResponse toUpdateStatusResponse(User user) {
        UpdateUserStatusResponse response = new UpdateUserStatusResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setNickname(user.getNickname());
        response.setStatus(user.getStatus());
        response.setUpdatedDate(user.getUpdatedDate());
        return response;
    }
}

