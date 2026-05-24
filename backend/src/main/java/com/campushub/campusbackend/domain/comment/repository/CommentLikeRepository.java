package com.campushub.campusbackend.domain.comment.repository;

/**
 * 评论点赞仓储接口。
 */
public interface CommentLikeRepository {

    /**
     * 检查指定用户是否已对指定评论点赞。
     *
     * @param commentId 评论ID
     * @param userId 用户ID
     * @return true 表示已点赞
     */
    boolean existsByCommentIdAndUserId(Long commentId, Long userId);

    /**
     * 保存点赞记录。
     *
     * @param commentId 评论ID
     * @param userId 用户ID
     */
    void save(Long commentId, Long userId);

    /**
     * 删除指定用户对评论的点赞。
     *
     * @param commentId 评论ID
     * @param userId 用户ID
     */
    void deleteByCommentIdAndUserId(Long commentId, Long userId);

    /**
     * 统计指定评论的点赞数。
     *
     * @param commentId 评论ID
     * @return 点赞总数
     */
    long countByCommentId(Long commentId);
}
