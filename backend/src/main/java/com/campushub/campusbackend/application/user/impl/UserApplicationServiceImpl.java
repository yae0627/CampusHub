package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.application.user.dto.request.UpdateUserAvatarRequest;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserPasswordRequest;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserProfileRequest;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserAvatarResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserProfileResponse;
import com.campushub.campusbackend.application.user.dto.response.UserProfileResponse;
import com.campushub.campusbackend.application.user.dto.response.UserSearchResponse;

import java.util.List;
import java.util.stream.Collectors;
import com.campushub.campusbackend.application.user.service.UserApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.domain.user.service.PasswordService;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * 用户应用服务实现。
 */
@Service
public class UserApplicationServiceImpl implements UserApplicationService {
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final PasswordService passwordService;
    private final CreditRepository creditRepository;

    public UserApplicationServiceImpl(UserRepository userRepository, ImageRepository imageRepository, 
                                     PasswordService passwordService, CreditRepository creditRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.imageRepository = Objects.requireNonNull(imageRepository, "imageRepository cannot be null");
        this.passwordService = Objects.requireNonNull(passwordService, "passwordService cannot be null");
        this.creditRepository = Objects.requireNonNull(creditRepository, "creditRepository cannot be null");
    }

    @Override
    public UserProfileResponse getCurrentUserProfile(Long currentUserId) {
        return getUserProfile(currentUserId, currentUserId);
    }

    @Override
    public UserProfileResponse getUserProfile(Long currentUserId, Long userId) {
        requireUser(currentUserId);
        User user = requireUser(userId);
        return toProfileResponse(user);
    }

    @Override
    public UpdateUserProfileResponse updateUserProfile(Long currentUserId, Long userId, UpdateUserProfileRequest request) {
        ensureSelfAccess(currentUserId, userId);
        User user = requireUser(userId);
        validateRequest(request);

        user.updateProfile(trimToNull(request.getNickname()), parseCampusOrNull(request.getCampus()), trimToNull(request.getEmail()));
        userRepository.save(user);
        return toUpdateProfileResponse(user);
    }

    @Override
    public UpdateUserAvatarResponse updateUserAvatar(Long currentUserId, Long userId, UpdateUserAvatarRequest request) {
        ensureSelfAccess(currentUserId, userId);
        User user = requireUser(userId);
        validateRequest(request);

        Long imageId = request.getImageId();
        if (imageId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "imageId cannot be null");
        }

        Image image = imageRepository.findById(imageId)
            .orElseThrow(() -> new BusinessException(ErrorCode.IMAGE_NOT_FOUND));

        user.setAvatarUrl(image.getUrl());
        userRepository.save(user);
        return toAvatarResponse(user);
    }

    @Override
    public void updateUserPassword(Long currentUserId, Long userId, UpdateUserPasswordRequest request) {
        ensureSelfAccess(currentUserId, userId);
        User user = requireUser(userId);
        validateRequest(request);

        String currentPassword = trimToNull(request.getCurrentPassword());
        String newPassword = trimToNull(request.getNewPassword());
        String confirmNewPassword = trimToNull(request.getConfirmNewPassword());
        if (currentPassword == null || newPassword == null || confirmNewPassword == null) {
            throw new BusinessException(ErrorCode.AUTH_PASSWORD_INPUT_BLANK);
        }
        if (!newPassword.equals(confirmNewPassword)) {
            throw new BusinessException(ErrorCode.AUTH_NEW_PASSWORD_MISMATCH);
        }
        if (!isStrongPassword(newPassword)) {
            throw new BusinessException(ErrorCode.VALIDATION_PASSWORD_WEAK);
        }
        if (!passwordService.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_OLD_PASSWORD_INCORRECT);
        }

        user.changePassword(passwordService.encode(newPassword));
        userRepository.save(user);
    }

    @Override
    public void deleteUserAccount(Long currentUserId, Long userId) {
        ensureSelfAccess(currentUserId, userId);
        User user = requireUser(userId);
        user.deactivateAccount();
        userRepository.save(user);
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "userId cannot be null");
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void ensureSelfAccess(Long currentUserId, Long targetUserId) {
        if (currentUserId == null || targetUserId == null || !Objects.equals(currentUserId, targetUserId)) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
        }
    }

    private Campus parseCampusOrNull(String campusText) {
        String normalized = trimToNull(campusText);
        if (normalized == null) {
            return null;
        }
        try {
            return Campus.valueOf(normalized.toUpperCase());
        } catch (Exception ex) {
            throw new IllegalArgumentException("invalid campus: " + campusText);
        }
    }

    private boolean isStrongPassword(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }
        int categories = 0;
        if (password.matches(".*[A-Z].*")) categories++;
        if (password.matches(".*[a-z].*")) categories++;
        if (password.matches(".*\\d.*")) categories++;
        if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?`~].*")) categories++;
        return categories >= 2;
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Override
    public List<UserSearchResponse> searchUsers(Long currentUserId, String keyword) {
        requireUser(currentUserId);
        String kw = trimToNull(keyword);
        if (kw == null || kw.isEmpty()) {
            return List.of();
        }

        List<User> users = userRepository.findUsers(kw, null, 1, 100);
        return users.stream()
            .filter(u -> !u.getUserId().equals(currentUserId))
            .map(this::toSearchResponse)
            .collect(Collectors.toList());
    }

    private UserSearchResponse toSearchResponse(User user) {
        UserSearchResponse response = new UserSearchResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setStudentId(user.getStudentId());
        response.setNickname(user.getNickname());
        response.setCampus(user.getCampus() == null ? null : user.getCampus().name());
        response.setAvatarUrl(user.getAvatarUrl());
        return response;
    }

    private UserProfileResponse toProfileResponse(User user) {
        UserProfileResponse response = new UserProfileResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setStudentId(user.getStudentId());
        response.setNickname(user.getNickname());
        response.setCampus(user.getCampus() == null ? null : user.getCampus().name());
        response.setEmail(user.getEmail());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setIdentity(user.getIdentity() == null ? null : user.getIdentity().name());
        response.setStatus(user.getStatus() == null ? null : user.getStatus().name());
        
        // 关联查询信用信息
        Credit credit = creditRepository.findByUserId(user.getUserId())
            .orElse(null);
        if (credit != null) {
            response.setCreditScore(BigDecimal.valueOf(credit.getCreditScore()));
        } else {
            response.setCreditScore(BigDecimal.ZERO);
        }
        
        response.setRegistrationDate(user.getRegistrationDate());
        response.setLastLoginDate(user.getLastLoginDate());
        response.setUpdatedDate(user.getUpdatedDate());
        return response;
    }

    private UpdateUserProfileResponse toUpdateProfileResponse(User user) {
        UpdateUserProfileResponse response = new UpdateUserProfileResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setStudentId(user.getStudentId());
        response.setNickname(user.getNickname());
        response.setCampus(user.getCampus() == null ? null : user.getCampus().name());
        response.setEmail(user.getEmail());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setIdentity(user.getIdentity() == null ? null : user.getIdentity().name());
        response.setStatus(user.getStatus() == null ? null : user.getStatus().name());
        response.setUpdatedDate(user.getUpdatedDate());
        return response;
    }

    private UpdateUserAvatarResponse toAvatarResponse(User user) {
        UpdateUserAvatarResponse response = new UpdateUserAvatarResponse();
        response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        response.setAvatarUrl(user.getAvatarUrl());
        return response;
    }
}


