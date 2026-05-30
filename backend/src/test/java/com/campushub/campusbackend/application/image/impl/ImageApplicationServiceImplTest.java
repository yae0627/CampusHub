package com.campushub.campusbackend.application.image.impl;

import com.campushub.campusbackend.application.image.dto.request.UploadImageRequest;
import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.image.service.ImageStorageService;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImageApplicationServiceImplTest {

    @Mock
    private ImageRepository imageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ImageStorageService imageStorageService;

    @InjectMocks
    private ImageApplicationServiceImpl service;

    // === upload ===

    @Test
    void upload_success_shouldStoreAndSave() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(imageStorageService.store(anyString(), eq("image/png"), any(byte[].class)))
            .thenReturn("https://example.com/img.png");

        byte[] content = new byte[100];
        String base64 = Base64.getEncoder().encodeToString(content);

        UploadImageRequest request = new UploadImageRequest();
        request.setFileName("test.png");
        request.setMimeType("image/png");
        request.setSize(100L);
        request.setBase64Content(base64);

        ImageItemResponse response = service.upload(request, 10L);

        assertNotNull(response);
        assertEquals("https://example.com/img.png", response.getUrl());
        verify(imageStorageService).store(anyString(), eq("image/png"), any(byte[].class));
        verify(imageRepository).save(any(Image.class));
    }

    @Test
    void upload_invalidMimeType_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        UploadImageRequest request = new UploadImageRequest();
        request.setFileName("test.txt");
        request.setMimeType("text/plain");
        request.setSize(100L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(request, 10L));
        assertEquals(ErrorCode.IMAGE_INVALID_TYPE.getCode(), ex.getCode());
    }

    @Test
    void upload_sizeExceeded_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        UploadImageRequest request = new UploadImageRequest();
        request.setFileName("big.png");
        request.setMimeType("image/png");
        request.setSize(11L * 1024 * 1024); // > 10MB

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(request, 10L));
        assertEquals(ErrorCode.IMAGE_TOO_LARGE.getCode(), ex.getCode());
    }

    @Test
    void upload_invalidBase64_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        UploadImageRequest request = new UploadImageRequest();
        request.setFileName("test.png");
        request.setMimeType("image/png");
        request.setSize(10L);
        request.setBase64Content("not-valid-base64!!");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(request, 10L));
        assertEquals(ErrorCode.IMAGE_BASE64_INVALID.getCode(), ex.getCode());
    }

    @Test
    void upload_sizeMismatch_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        byte[] content = new byte[100];
        String base64 = Base64.getEncoder().encodeToString(content);

        UploadImageRequest request = new UploadImageRequest();
        request.setFileName("test.png");
        request.setMimeType("image/png");
        request.setSize(200L); // mismatch actual 100 bytes
        request.setBase64Content(base64);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(request, 10L));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void upload_nullRequest_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(null, 10L));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    // === getById ===

    @Test
    void getById_success_shouldReturnImage() {
        User user = TestDataFactory.createNormalUser(10L);
        Image image = Image.uploadImage(10L, "https://example.com/img.png", "img.png", 100L, "image/png", null);
        image.setImageId(1L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(imageRepository.findById(1L)).thenReturn(Optional.of(image));

        ImageItemResponse response = service.getById(1L, 10L);

        assertNotNull(response);
        assertEquals(1L, response.getImageId());
    }

    @Test
    void getById_imageNotFound_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        when(imageRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.getById(1L, 10L));
    }

    // === delete ===

    @Test
    void delete_owner_shouldDelete() {
        User user = TestDataFactory.createNormalUser(10L);
        Image image = Image.uploadImage(10L, "url", "name", 100L, "image/png", null);
        image.setImageId(1L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(imageRepository.findById(1L)).thenReturn(Optional.of(image));

        service.delete(1L, 10L);

        verify(imageStorageService).delete(image);
        verify(imageRepository).deleteById(1L);
    }

    @Test
    void delete_admin_shouldDelete() {
        User admin = TestDataFactory.createAdminUser(1L);
        Image image = Image.uploadImage(10L, "url", "name", 100L, "image/png", null);
        image.setImageId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(imageRepository.findById(1L)).thenReturn(Optional.of(image));

        service.delete(1L, 1L);

        verify(imageRepository).deleteById(1L);
    }

    @Test
    void delete_notOwnerNotAdmin_shouldThrow() {
        User otherUser = TestDataFactory.createNormalUser(30L);
        Image image = Image.uploadImage(10L, "url", "name", 100L, "image/png", null);
        image.setImageId(1L);
        when(userRepository.findById(30L)).thenReturn(Optional.of(otherUser));
        when(imageRepository.findById(1L)).thenReturn(Optional.of(image));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.delete(1L, 30L));
        assertEquals(ErrorCode.IMAGE_ACCESS_DENIED.getCode(), ex.getCode());
    }
}
