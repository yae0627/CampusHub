package com.campushub.campusbackend.application.image.impl;

import com.campushub.campusbackend.application.image.dto.request.UploadImageRequest;
import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import com.campushub.campusbackend.application.image.service.ImageApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.domain.image.service.ImageStorageService;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * 图片应用服务实现。
 */
@Service
public class ImageApplicationServiceImpl implements ImageApplicationService {
    private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;

    private final ImageRepository imageRepository;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;

    public ImageApplicationServiceImpl(
        ImageRepository imageRepository,
        UserRepository userRepository,
        ImageStorageService imageStorageService
    ) {
        this.imageRepository = Objects.requireNonNull(imageRepository, "imageRepository cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.imageStorageService = Objects.requireNonNull(imageStorageService, "imageStorageService cannot be null");
    }

    @Override
    public ImageItemResponse upload(UploadImageRequest request, Long currentUserId) {
        User currentUser = requireUser(currentUserId);
        validateRequest(request);

        String fileName = trimToNull(request.getFileName());
        String mimeType = trimToNull(request.getMimeType());
        String base64Content = trimToNull(request.getBase64Content());
        Long size = request.getSize();

        if (fileName == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "fileName cannot be blank");
        }
        if (mimeType == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "mimeType cannot be blank");
        }
        if (!mimeType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(ErrorCode.IMAGE_INVALID_TYPE);
        }
        if (size == null || size <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "size must be greater than 0");
        }
        if (size > MAX_IMAGE_SIZE_BYTES) {
            throw new BusinessException(ErrorCode.IMAGE_TOO_LARGE);
        }
        if (base64Content == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "base64Content cannot be blank");
        }

        byte[] decodedBytes = decodeBase64Content(base64Content);
        if ((long) decodedBytes.length != size) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "size does not match base64 content length");
        }

        String url;
        try {
            url = imageStorageService.store(fileName, mimeType, decodedBytes);
        } catch (IllegalStateException ex) {
            throw new BusinessException(ErrorCode.IMAGE_STORAGE_ERROR, ex.getMessage());
        }

        Image image = Image.uploadImage(currentUser.getUserId(), url, fileName, size, mimeType, null);
        imageRepository.save(image);
        return toResponse(image);
    }

    @Override
    public ImageItemResponse getById(Long imageId, Long currentUserId) {
        requireUser(currentUserId);
        Image image = requireImage(imageId);
        return toResponse(image);
    }

    @Override
    public void delete(Long imageId, Long currentUserId) {
        User currentUser = requireUser(currentUserId);
        Image image = requireImage(imageId);
        if (!isOwner(currentUser, image) && !isAdmin(currentUser)) {
            throw new BusinessException(ErrorCode.IMAGE_ACCESS_DENIED);
        }

        try {
            imageStorageService.delete(image);
        } catch (IllegalStateException ex) {
            throw new BusinessException(ErrorCode.IMAGE_STORAGE_ERROR, ex.getMessage());
        }
        imageRepository.deleteById(imageId);
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "currentUserId cannot be null");
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private Image requireImage(Long imageId) {
        if (imageId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "imageId cannot be null");
        }
        return imageRepository.findById(imageId)
            .orElseThrow(() -> new BusinessException(ErrorCode.IMAGE_NOT_FOUND));
    }

    private boolean isOwner(User currentUser, Image image) {
        return currentUser.getUserId() != null && currentUser.getUserId().equals(image.getUploaderId());
    }

    private boolean isAdmin(User currentUser) {
        return currentUser.getIdentity() == Identity.ADMIN;
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
        }
    }

    private byte[] decodeBase64Content(String base64Content) {
        String normalized = stripDataUriPrefix(base64Content);
        try {
            return Base64.getDecoder().decode(normalized);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.IMAGE_BASE64_INVALID);
        }
    }

    private String stripDataUriPrefix(String base64Content) {
        int commaIndex = base64Content.indexOf(',');
        if (commaIndex >= 0 && base64Content.substring(0, commaIndex).toLowerCase(Locale.ROOT).contains("base64")) {
            return base64Content.substring(commaIndex + 1).trim();
        }
        return base64Content.trim();
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ImageItemResponse toResponse(Image image) {
        ImageItemResponse response = new ImageItemResponse();
        response.setImageId(image.getImageId());
        response.setUrl(image.getUrl());
        response.setName(image.getName());
        response.setSize(image.getSize());
        response.setMimeType(image.getMimeType());
        response.setDescription(image.getDescription());
        response.setUploadedDate(image.getUploadedDate());
        return response;
    }
}
