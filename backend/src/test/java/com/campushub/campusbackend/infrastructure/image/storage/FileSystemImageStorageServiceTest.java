package com.campushub.campusbackend.infrastructure.image.storage;

import com.campushub.campusbackend.domain.image.model.Image;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileSystemImageStorageServiceTest {

    private FileSystemImageStorageService service;
    private Path tempDir;

    @BeforeEach
    void setUp(@TempDir Path tempDir) throws Exception {
        this.tempDir = tempDir;
        service = new FileSystemImageStorageService(
            tempDir.toString(),
            "/uploads/images"
        );
    }

    @AfterEach
    void tearDown() throws Exception {
        // Clean up
    }

    @Test
    void constructor_shouldCreateDirectory() {
        assertTrue(Files.exists(tempDir));
    }

    @Test
    void store_shouldSaveFileAndReturnUrl() throws Exception {
        byte[] content = "test image content".getBytes();
        String url = service.store("photo.jpg", "image/jpeg", content);

        assertNotNull(url);
        assertTrue(url.startsWith("/uploads/images/"));
        assertTrue(url.endsWith(".jpg"));
    }

    @Test
    void store_png_shouldUsePngExtension() throws Exception {
        byte[] content = "png content".getBytes();
        String url = service.store("photo.png", "image/png", content);

        assertTrue(url.endsWith(".png"));
    }

    @Test
    void store_gif_shouldUseGifExtension() throws Exception {
        byte[] content = "gif content".getBytes();
        String url = service.store("photo.gif", "image/gif", content);

        assertTrue(url.endsWith(".gif"));
    }

    @Test
    void store_unknownMime_shouldFallbackToExtension() throws Exception {
        byte[] content = "unknown".getBytes();
        String url = service.store("photo.jpeg", "application/octet-stream", content);

        assertTrue(url.endsWith(".jpeg"));
    }

    @Test
    void store_nullContent_shouldThrow() {
        assertThrows(NullPointerException.class, () -> service.store("test.jpg", "image/jpeg", null));
    }

    @Test
    void delete_nullImage_shouldSkip() {
        assertDoesNotThrow(() -> service.delete(null));
    }

    @Test
    void delete_nullUrl_shouldSkip() {
        Image image = new Image();
        assertDoesNotThrow(() -> service.delete(image));
    }

    @Test
    void delete_validFile_shouldDelete() throws Exception {
        byte[] content = "to be deleted".getBytes();
        String url = service.store("test.jpg", "image/jpeg", content);

        Image image = new Image();
        image.setUrl(url);

        service.delete(image);

        // Verify file was deleted by extracting the filename from URL
        String fileName = url.substring(url.lastIndexOf('/') + 1);
        assertFalse(Files.exists(tempDir.resolve(fileName)));
    }
}
