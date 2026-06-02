package com.campushub.campusbackend.infrastructure.persistence.review.jpa;

import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 仓储接口，操作 ReviewJpaEntity。
 */
public interface SpringDataReviewJpaRepository extends JpaRepository<ReviewJpaEntity, Long> {

    /**
     * 按订单 ID 查询所有评价。
     */
    List<ReviewJpaEntity> findByOrderId(Long orderId);

    /**
     * 按订单 ID 和状态查询评价。
     */
    List<ReviewJpaEntity> findByOrderIdAndStatus(Long orderId, ReviewStatus status);

    /**
     * 按订单、评价者、被评价者查询（防止重复提交）。
     */
    Optional<ReviewJpaEntity> findByOrderIdAndFromUserIdAndToUserId(Long orderId,
                                                                     Long fromUserId,
                                                                     Long toUserId);

    /**
     * 检查是否存在指定的评价。
     */
    boolean existsByOrderIdAndFromUserIdAndToUserId(Long orderId, Long fromUserId,
                                                     Long toUserId);

    /**
     * 按评价者 ID 分页查询。
     */
    Page<ReviewJpaEntity> findByFromUserId(Long fromUserId, Pageable pageable);

    /**
     * 按被评价者 ID 分页查询。
     */
    Page<ReviewJpaEntity> findByToUserId(Long toUserId, Pageable pageable);

    /**
     * 统计被评价者的评价数（仅 ACTIVE 状态）。
     */
    long countByToUserIdAndStatus(Long toUserId, ReviewStatus status);

    /**
     * 统计被评价者的平均评分（仅 ACTIVE 状态）。
     */
    @Query("SELECT AVG(r.rating) FROM ReviewJpaEntity r WHERE r.toUserId = :toUserId AND r.status = :status")
    Double getAverageRatingByToUserId(@Param("toUserId") Long toUserId,
                                      @Param("status") ReviewStatus status);

    /**
     * 按订单 ID 查询评价数量。
     */
    long countByOrderId(Long orderId);

    /**
     * 原子更新评价的评分和评论（支持乐观锁）。
     * 仅当版本匹配时才更新，否则返回 0。
     *
     * @param reviewId 评价 ID
     * @param newRating 新评分
     * @param newComment 新评论
     * @param expectedVersion 期望的版本号
     * @param expectedStatus 期望的状态（应为 ACTIVE）
     * @return 更新行数（0 表示版本冲突或状态不符）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ReviewJpaEntity r SET r.rating = :newRating, " +
           "r.comment = :newComment, r.updatedDate = CURRENT_TIMESTAMP, " +
           "r.version = r.version + 1 " +
           "WHERE r.reviewId = :reviewId AND r.status = :expectedStatus AND r.version = :expectedVersion")
    int updateReviewRatingAndCommentWithVersion(
            @Param("reviewId") Long reviewId,
            @Param("newRating") BigDecimal newRating,
            @Param("newComment") String newComment,
            @Param("expectedVersion") Long expectedVersion,
            @Param("expectedStatus") ReviewStatus expectedStatus);

    /**
     * 原子更新评价状态为 DELETED（支持乐观锁）。
     * 仅当版本匹配且当前状态为 ACTIVE 时才更新，否则返回 0。
     *
     * @param reviewId 评价 ID
     * @param expectedVersion 期望的版本号
     * @return 更新行数（0 表示版本冲突或状态不符）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ReviewJpaEntity r SET r.status = 'DELETED', " +
           "r.updatedDate = CURRENT_TIMESTAMP, r.version = r.version + 1 " +
           "WHERE r.reviewId = :reviewId AND r.status = 'ACTIVE' AND r.version = :expectedVersion")
    int deleteReviewWithVersion(
            @Param("reviewId") Long reviewId,
            @Param("expectedVersion") Long expectedVersion);
}