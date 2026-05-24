package com.campushub.campusbackend.application.comment.service;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentLikeResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;

/**
 * 评论应用服务接口。
 */
public interface CommentApplicationService {

    /**
     * 发表评论。
     *
     * @param currentUserId 当前用户ID
     * @param request 评论请求
     * @return 评论结果
     */
    CreateCommentResponse createComment(Long currentUserId, CreateCommentRequest request);

    /**
     * 分页查询指定目标的顶级评论。
     *
     * @param targetId 目标ID
     * @param targetType 目标类型
     * @param page 页码
     * @param pageSize 每页条数
     * @return 评论分页数据
     */
    CommentPageResponse listComments(Long targetId, String targetType, int page, int pageSize);

    /**
     * 分页查询指定父评论的回复。
     *
     * @param parentCommentId 父评论ID
     * @param page 页码
     * @param pageSize 每页条数
     * @return 回复分页数据
     */
    CommentPageResponse listReplies(Long parentCommentId, int page, int pageSize);

    /**
     * 删除评论。
     *
     * @param currentUserId 当前用户ID
     * @param commentId 评论ID
     */
    void deleteComment(Long currentUserId, Long commentId);

    /**
     * 点赞评论。
     *
     * @param currentUserId 当前用户ID
     * @param commentId 评论ID
     * @return 点赞结果
     */
    CommentLikeResponse likeComment(Long currentUserId, Long commentId);

    /**
     * 取消点赞评论。
     *
     * @param currentUserId 当前用户ID
     * @param commentId 评论ID
     * @return 取消点赞结果
     */
    CommentLikeResponse unlikeComment(Long currentUserId, Long commentId);
}
