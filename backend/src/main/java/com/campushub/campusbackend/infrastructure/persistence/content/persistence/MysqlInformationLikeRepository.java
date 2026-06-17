package com.campushub.campusbackend.infrastructure.persistence.content.persistence;

import com.campushub.campusbackend.domain.content.repository.InformationLikeRepository;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.InformationLikeJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.SpringDataInformationLikeJpaRepository;

import java.time.LocalDateTime;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的资讯点赞仓储实现。
 */
@Repository
@Primary
public class MysqlInformationLikeRepository implements InformationLikeRepository {
    private final SpringDataInformationLikeJpaRepository jpaRepository;

    public MysqlInformationLikeRepository(SpringDataInformationLikeJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsByUserIdAndContentId(Long userId, Long contentId) {
        return jpaRepository.existsByUserIdAndContentId(userId, contentId);
    }

    @Override
    public void save(Long userId, Long contentId) {
        InformationLikeJpaEntity entity = new InformationLikeJpaEntity();
        entity.setUserId(userId);
        entity.setContentId(contentId);
        entity.setCreatedDate(LocalDateTime.now());
        jpaRepository.save(entity);
    }

    @Override
    public void deleteByUserIdAndContentId(Long userId, Long contentId) {
        jpaRepository.deleteByUserIdAndContentId(userId, contentId);
    }

    @Override
    public long countByContentId(Long contentId) {
        return jpaRepository.countByContentId(contentId);
    }
}

