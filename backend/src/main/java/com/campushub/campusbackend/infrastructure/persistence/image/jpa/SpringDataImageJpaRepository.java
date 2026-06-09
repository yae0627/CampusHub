package com.campushub.campusbackend.infrastructure.persistence.image.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 图片仓储。
 */
public interface SpringDataImageJpaRepository extends JpaRepository<ImageJpaEntity, Long> {
}

