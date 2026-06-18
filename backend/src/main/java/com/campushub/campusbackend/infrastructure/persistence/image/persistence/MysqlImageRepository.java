package com.campushub.campusbackend.infrastructure.persistence.image.persistence;

import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.infrastructure.persistence.image.jpa.ImageJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.image.jpa.SpringDataImageJpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的图片仓储实现。
 */
@Repository
@Primary
public class MysqlImageRepository implements ImageRepository {
    private final SpringDataImageJpaRepository jpaRepository;

    public MysqlImageRepository(SpringDataImageJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Image> findById(Long imageId) {
        return jpaRepository.findById(imageId).map(this::toDomain);
    }

    @Override
    public void save(Image image) {
        ImageJpaEntity saved = jpaRepository.save(toEntity(image));
        image.setImageId(saved.getImageId());
    }

    @Override
    public void deleteById(Long imageId) {
        jpaRepository.deleteById(imageId);
    }

    @Override
    public List<Image> findAllByIds(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        return jpaRepository.findAllById(imageIds).stream()
            .map(this::toDomain)
            .toList();
    }

    /**
     * 将 JPA 实体转换为图片领域模型。
     *
     * @param entity 图片 JPA 实体
     * @return 图片领域模型
     */
    private Image toDomain(ImageJpaEntity entity) {
        Image image = new Image();
        image.setImageId(entity.getImageId());
        image.setUploaderId(entity.getUploaderId());
        image.setUrl(entity.getUrl());
        image.setName(entity.getName());
        image.setSize(entity.getSize());
        image.setMimeType(entity.getMimeType());
        image.setDescription(entity.getDescription());
        image.setUploadedDate(entity.getUploadedDate());
        return image;
    }

    /**
     * 将图片领域模型转换为 JPA 实体。
     *
     * @param image 图片领域模型
     * @return 图片 JPA 实体
     */
    private ImageJpaEntity toEntity(Image image) {
        ImageJpaEntity entity = new ImageJpaEntity();
        entity.setImageId(image.getImageId());
        entity.setUploaderId(image.getUploaderId());
        entity.setUrl(image.getUrl());
        entity.setName(image.getName());
        entity.setSize(image.getSize());
        entity.setMimeType(image.getMimeType());
        entity.setDescription(image.getDescription());
        entity.setUploadedDate(image.getUploadedDate());
        return entity;
    }
}

