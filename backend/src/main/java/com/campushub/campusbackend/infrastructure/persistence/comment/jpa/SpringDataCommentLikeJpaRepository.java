package com.campushub.campusbackend.infrastructure.persistence.comment.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 评论点赞仓储。
 */
public interface SpringDataCommentLikeJpaRepository extends JpaRepository<CommentLikeJpaEntity, Long> {

    /**
     * 检查指定用户是否对指定评论点过赞。
     *
     * @param commentId 评论 ID
     * @param userId    用户 ID
     * @return 如果已点赞返回 true，否则返回 false
     */
    boolean existsByCommentIdAndUserId(Long commentId, Long userId);

    /**
     * 删除指定用户对指定评论的点赞记录。
     *
     * @param commentId 评论 ID
     * @param userId    用户 ID
     */
    void deleteByCommentIdAndUserId(Long commentId, Long userId);

    /**
     * 统计指定评论的点赞总数。
     *
     * @param commentId 评论 ID
     * @return 点赞总数
     */
    long countByCommentId(Long commentId);
}

