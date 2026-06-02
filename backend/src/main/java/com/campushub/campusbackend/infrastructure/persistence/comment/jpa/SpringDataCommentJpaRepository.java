package com.campushub.campusbackend.infrastructure.persistence.comment.jpa;

import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 评论仓储。
 */
public interface SpringDataCommentJpaRepository extends JpaRepository<CommentJpaEntity, Long> {

    /**
     * 根据目标类型和目标 ID 查询顶级评论（非回复），分页返回。
     *
     * @param targetType 目标类型（如资讯）
     * @param targetId   目标 ID
     * @param pageable   分页参数
     * @return 顶级评论分页结果
     */
    Page<CommentJpaEntity> findByTargetTypeAndTargetIdAndParentCommentIdIsNull(
        CommentTargetType targetType,
        Long targetId,
        Pageable pageable
    );

    /**
     * 统计指定目标下的顶级评论数量。
     *
     * @param targetType 目标类型
     * @param targetId   目标 ID
     * @return 顶级评论总数
     */
    long countByTargetTypeAndTargetIdAndParentCommentIdIsNull(CommentTargetType targetType, Long targetId);

    /**
     * 根据父评论 ID 查询所有回复（子评论），分页返回。
     *
     * @param parentCommentId 父评论 ID
     * @param pageable        分页参数
     * @return 回复分页结果
     */
    Page<CommentJpaEntity> findByParentCommentId(Long parentCommentId, Pageable pageable);

    /**
     * 统计指定父评论下的回复数量。
     *
     * @param parentCommentId 父评论 ID
     * @return 回复总数
     */
    long countByParentCommentId(Long parentCommentId);

    // ===== 原子计数操作 =====

    @Modifying
    @Query("UPDATE CommentJpaEntity c SET c.likeCount = c.likeCount + 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.commentId = :commentId")
    int incrementLikeCount(@Param("commentId") Long commentId);

    @Modifying
    @Query("UPDATE CommentJpaEntity c SET c.likeCount = c.likeCount - 1, c.updatedDate = CURRENT_TIMESTAMP WHERE c.commentId = :commentId AND c.likeCount > 0")
    int decrementLikeCount(@Param("commentId") Long commentId);
}

