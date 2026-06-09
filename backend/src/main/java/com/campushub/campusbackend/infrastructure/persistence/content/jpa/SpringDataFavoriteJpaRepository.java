package com.campushub.campusbackend.infrastructure.persistence.content.jpa;

import com.campushub.campusbackend.domain.content.enums.ContentType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 收藏仓储。
 */
public interface SpringDataFavoriteJpaRepository extends JpaRepository<FavoriteJpaEntity, Long> {

    /**
     * 根据用户 ID 和内容 ID 查询收藏记录。
     *
     * @param userId  用户 ID
     * @param contentId 内容 ID
     * @return 收藏记录 Optional
     */
    Optional<FavoriteJpaEntity> findByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 检查指定用户是否已收藏指定内容。
     *
     * @param userId  用户 ID
     * @param contentId 内容 ID
     * @return 如果已收藏返回 true，否则返回 false
     */
    boolean existsByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 根据用户 ID 分页查询收藏列表。
     *
     * @param userId   用户 ID
     * @param pageable 分页参数
     * @return 收藏分页结果
     */
    Page<FavoriteJpaEntity> findByUserId(Long userId, Pageable pageable);

    Page<FavoriteJpaEntity> findByUserIdAndContentType(Long userId, ContentType contentType, Pageable pageable);

    /**
     * 统计指定用户的收藏总数。
     *
     * @param userId 用户 ID
     * @return 收藏总数
     */
    long countByUserId(Long userId);

    long countByUserIdAndContentType(Long userId, ContentType contentType);

    /**
     * 删除指定用户对指定内容的收藏记录。
     *
     * @param userId  用户 ID
     * @param contentId 内容 ID
     */
    void deleteByUserIdAndContentId(Long userId, Long contentId);
}

