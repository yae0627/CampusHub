package com.campushub.campusbackend.infrastructure.persistence.content.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 资讯点赞仓储。
 */
public interface SpringDataInformationLikeJpaRepository extends JpaRepository<InformationLikeJpaEntity, Long> {

    /**
     * 检查指定用户是否对指定内容点过赞。
     *
     * @param userId  用户 ID
     * @param contentId 内容 ID
     * @return 如果已点赞返回 true，否则返回 false
     */
    boolean existsByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 删除指定用户对指定内容的点赞记录。
     *
     * @param userId  用户 ID
     * @param contentId 内容 ID
     */
    void deleteByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 统计指定内容的点赞总数。
     *
     * @param contentId 内容 ID
     * @return 点赞总数
     */
    long countByContentId(Long contentId);
}

