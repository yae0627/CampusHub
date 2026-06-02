package com.campushub.campusbackend.infrastructure.persistence.image.persistence;

import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(MysqlImageRepository.class)
class MysqlImageRepositoryTest {

    @Autowired
    private ImageRepository imageRepository;

    private Image savedImage;

    @BeforeEach
    void setUp() {
        Image image = Image.uploadImage(10L, "https://example.com/img.png", "test.png", 1024L, "image/png", null);
        imageRepository.save(image);
        savedImage = image;
    }

    @Test
    void save_shouldPersistWithId() {
        assertNotNull(savedImage.getImageId());
        assertEquals("https://example.com/img.png", savedImage.getUrl());
    }

    @Test
    void findById_existing_shouldReturnImage() {
        Optional<Image> result = imageRepository.findById(savedImage.getImageId());
        assertTrue(result.isPresent());
        assertEquals("test.png", result.get().getName());
    }

    @Test
    void findById_notExisting_shouldReturnEmpty() {
        assertTrue(imageRepository.findById(999L).isEmpty());
    }

    @Test
    void deleteById_shouldRemoveImage() {
        imageRepository.deleteById(savedImage.getImageId());
        assertTrue(imageRepository.findById(savedImage.getImageId()).isEmpty());
    }
}
