package com.campushub.campusbackend.application.comment.service;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentLikeResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;

/**
 * 评论应用服务接口。
 */
public interface CommentApplicationService {

    CreateCommentResponse createComment(Long currentUserId, CreateCommentRequest request);

    CommentPageResponse listComments(Long targetId, String targetType, int page, int pageSize);

    CommentPageResponse listReplies(Long parentCommentId, int page, int pageSize);

    void deleteComment(Long currentUserId, Long commentId);

    CommentLikeResponse likeComment(Long currentUserId, Long commentId);

    CommentLikeResponse unlikeComment(Long currentUserId, Long commentId);
}
