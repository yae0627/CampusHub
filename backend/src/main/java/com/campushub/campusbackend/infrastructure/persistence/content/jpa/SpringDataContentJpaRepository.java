package com.campushub.campusbackend.infrastructure.persistence.content.jpa;

import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 内容仓储。
 */
public interface SpringDataContentJpaRepository extends JpaRepository<ContentJpaEntity, Long>, JpaSpecificationExecutor<ContentJpaEntity> {
    
    /**
     * 乐观锁更新需求状态和版本号。
     * 只有当当前版本号匹配时才更新，同时自动递增版本号。
     * 
     * @param demandId 需求ID
     * @param expectedStatus 期望的当前状态
     * @param newStatus 新状态
     * @param expectedVersion 期望的版本号
     * @return 更新的行数（0 表示版本冲突）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ContentJpaEntity c SET c.demandStatus = :newStatus, " +
           "c.version = c.version + 1, c.updatedDate = CURRENT_TIMESTAMP " +
           "WHERE c.contentId = :demandId AND c.contentType = 'DEMAND' " +
           "AND c.demandStatus = :expectedStatus AND c.version = :expectedVersion")
    int updateDemandStatusWithVersion(@Param("demandId") Long demandId,
                                       @Param("expectedStatus") DemandStatus expectedStatus,
                                       @Param("newStatus") DemandStatus newStatus,
                                       @Param("expectedVersion") Long expectedVersion);

    /**
     * 查询指定内容的类型（单次查询，避免 resolveContentType 中的双重查询）。
     */
    @Query("SELECT c.contentType FROM ContentJpaEntity c WHERE c.contentId = :contentId")
    Optional<ContentType> findContentTypeById(@Param("contentId") Long contentId);

    // ===== 原子计数操作，解决读-改-写并发丢失问题 =====

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.likeCount = c.likeCount + 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId")
    int incrementLikeCount(@Param("contentId") Long contentId);

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.likeCount = c.likeCount - 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId AND c.likeCount > 0")
    int decrementLikeCount(@Param("contentId") Long contentId);

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.commentCount = c.commentCount + 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId")
    int incrementCommentCount(@Param("contentId") Long contentId);

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.commentCount = c.commentCount - 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId AND c.commentCount > 0")
    int decrementCommentCount(@Param("contentId") Long contentId);

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.favoriteCount = c.favoriteCount + 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId")
    int incrementFavoriteCount(@Param("contentId") Long contentId);

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.favoriteCount = c.favoriteCount - 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId AND c.favoriteCount > 0")
    int decrementFavoriteCount(@Param("contentId") Long contentId);

    @Modifying
    @Query("UPDATE ContentJpaEntity c SET c.viewCount = c.viewCount + 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.contentId = :contentId")
    int incrementViewCount(@Param("contentId") Long contentId);
}
