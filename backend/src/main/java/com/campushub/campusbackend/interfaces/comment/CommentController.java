package com.campushub.campusbackend.interfaces.comment;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentLikeResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.application.comment.service.CommentApplicationService;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评论接口。
 */
@RestController
@RequestMapping("/api/comments")
public class CommentController {
    private final CommentApplicationService commentApplicationService;
    private final AuthContextService authContextService;

    public CommentController(CommentApplicationService commentApplicationService, AuthContextService authContextService) {
        this.commentApplicationService = commentApplicationService;
        this.authContextService = authContextService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CreateCommentResponse>> createComment(
        @RequestBody CreateCommentRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateCommentResponse response = commentApplicationService.createComment(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("评论成功", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CommentPageResponse>> listComments(
        @RequestParam(name = "targetId", required = false) Long targetId,
        @RequestParam(name = "targetType", required = false) String targetType,
        @RequestParam(name = "parentCommentId", required = false) Long parentCommentId,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize
    ) {
        int safePage = page == null ? 1 : page;
        int safePageSize = pageSize == null ? 10 : pageSize;

        CommentPageResponse response;
        if (parentCommentId != null) {
            response = commentApplicationService.listReplies(parentCommentId, safePage, safePageSize);
        } else if (targetId != null && targetType != null) {
            response = commentApplicationService.listComments(targetId, targetType, safePage, safePageSize);
        } else {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                "请提供 targetId+targetType 或 parentCommentId");
        }
        return ResponseEntity.ok(ApiResponse.success("获取评论列表成功", response));
    }

    @PostMapping("/{commentId}/like")
    public ResponseEntity<ApiResponse<CommentLikeResponse>> likeComment(
        @PathVariable Long commentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CommentLikeResponse response = commentApplicationService.likeComment(currentUserId, commentId);
        return ResponseEntity.ok(ApiResponse.success("点赞成功", response));
    }

    @DeleteMapping("/{commentId}/like")
    public ResponseEntity<ApiResponse<CommentLikeResponse>> unlikeComment(
        @PathVariable Long commentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CommentLikeResponse response = commentApplicationService.unlikeComment(currentUserId, commentId);
        return ResponseEntity.ok(ApiResponse.success("取消点赞成功", response));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(
        @PathVariable Long commentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        commentApplicationService.deleteComment(currentUserId, commentId);
        return ResponseEntity.ok(ApiResponse.success("删除成功", null));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
