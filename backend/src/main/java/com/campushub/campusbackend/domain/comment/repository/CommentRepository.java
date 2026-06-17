package com.campushub.campusbackend.domain.comment.repository;

import com.campushub.campusbackend.domain.comment.model.Comment;
import java.util.List;
import java.util.Optional;

/**
 * 评论仓储接口。
 */
public interface CommentRepository {

    /**
     * 根据ID查询评论。
     *
     * @param commentId 评论ID
     * @return 评论实体，不存在时返回空
     */
    Optional<Comment> findById(Long commentId);

    /**
     * 分页查询指定目标的顶级评论。
     *
     * @param targetId 目标ID
     * @param targetType 目标类型
     * @param page 页码
     * @param pageSize 每页条数
     * @return 顶级评论列表
     */
    List<Comment> findTopLevelByTarget(Long targetId, String targetType, int page, int pageSize);

    /**
     * 分页查询指定父评论的回复。
     *
     * @param parentCommentId 父评论ID
     * @param page 页码
     * @param pageSize 每页条数
     * @return 回复评论列表
     */
    List<Comment> findRepliesByParentId(Long parentCommentId, int page, int pageSize);

    /**
     * 统计指定目标的顶级评论数。
     *
     * @param targetId 目标ID
     * @param targetType 目标类型
     * @return 顶级评论总数
     */
    long countTopLevelByTarget(Long targetId, String targetType);

    /**
     * 统计指定父评论的回复数。
     *
     * @param parentCommentId 父评论ID
     * @return 回复总数
     */
    long countRepliesByParentId(Long parentCommentId);

    /**
     * 保存评论。
     *
     * @param comment 评论实体
     */
    void save(Comment comment);

    /**
     * 根据ID删除评论。
     *
     * @param commentId 评论ID
     */
    void deleteById(Long commentId);

    /**
     * 检查评论是否存在。
     *
     * @param commentId 评论ID
     * @return true 表示存在
     */
    boolean existsById(Long commentId);

    /**
     * 原子递增评论点赞数。
     *
     * @param commentId 评论ID
     */
    void incrementLikeCount(Long commentId);

    /**
     * 原子递减评论点赞数。
     *
     * @param commentId 评论ID
     */
    void decrementLikeCount(Long commentId);
}
