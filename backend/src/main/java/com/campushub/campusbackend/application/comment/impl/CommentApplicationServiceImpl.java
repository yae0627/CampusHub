package com.campushub.campusbackend.application.comment.impl;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentLikeResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentListItemResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentReplyResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.application.comment.service.CommentApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.comment.enums.CommentStatus;
import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import com.campushub.campusbackend.domain.comment.model.Comment;
import com.campushub.campusbackend.domain.comment.repository.CommentRepository;
import com.campushub.campusbackend.domain.comment.repository.CommentLikeRepository;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 评论应用服务实现。
 */
@Service
public class CommentApplicationServiceImpl implements CommentApplicationService {
    private static final int MAX_TEXT_LENGTH = 500;

    private final CommentRepository commentRepository;
    private final ContentRepository contentRepository;
    private final UserRepository userRepository;
    private final CommentLikeRepository commentLikeRepository;

    public CommentApplicationServiceImpl(
        CommentRepository commentRepository,
        ContentRepository contentRepository,
        UserRepository userRepository,
        CommentLikeRepository commentLikeRepository
    ) {
        this.commentRepository = Objects.requireNonNull(commentRepository, "commentRepository cannot be null");
        this.contentRepository = Objects.requireNonNull(contentRepository, "contentRepository cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.commentLikeRepository = Objects.requireNonNull(commentLikeRepository, "commentLikeRepository cannot be null");
    }

    @Override
    @Transactional
    public CreateCommentResponse createComment(Long currentUserId, CreateCommentRequest request) {
        User author = requireUser(currentUserId);
        ensureCanComment(author);
        validateRequest(request);

        CommentTargetType targetType = parseTargetType(request.getTargetType());
        Long targetId = requireTargetId(request.getTargetId());
        Long parentCommentId = request.getParentCommentId();

        if (targetType == CommentTargetType.CONTENT && !contentRepository.existsById(targetId)) {
            throw new BusinessException(ErrorCode.CONTENT_NOT_FOUND);
        }
        if (parentCommentId != null && !commentRepository.existsById(parentCommentId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "parentCommentId not found");
        }
        String text = validateText(request.getText());

        Comment comment = Comment.create(targetType, targetId, author.getUserId(), parentCommentId, text);
        commentRepository.save(comment);

        if (targetType == CommentTargetType.CONTENT && parentCommentId == null) {
            contentRepository.incrementCommentCount(targetId);
        }

        CreateCommentResponse response = new CreateCommentResponse();
        response.setCommentId(comment.getCommentId());
        response.setTargetId(comment.getTargetId());
        response.setTargetType(comment.getTargetType().name());
        response.setAuthorId(comment.getAuthorId());
        response.setAuthorName(author.getNickname());
        response.setText(comment.getText());
        response.setLikeCount(comment.getLikeCount());
        response.setCreatedDate(comment.getCreatedDate());
        return response;
    }

    @Override
    public CommentPageResponse listComments(Long targetId, String targetType, int page, int pageSize) {
        CommentTargetType parsedType = parseTargetType(targetType);
        if (parsedType == CommentTargetType.CONTENT && !contentRepository.existsById(targetId)) {
            throw new BusinessException(ErrorCode.CONTENT_NOT_FOUND);
        }
        int safePage = page <= 0 ? 1 : page;
        int safePageSize = pageSize <= 0 ? 10 : pageSize;

        List<Comment> topLevel = commentRepository.findTopLevelByTarget(targetId, parsedType.name(), safePage, safePageSize);
        long total = commentRepository.countTopLevelByTarget(targetId, parsedType.name());

        List<CommentListItemResponse> items = new ArrayList<>();
        for (Comment comment : topLevel) {
            CommentListItemResponse item = toListItem(comment);
            // 附带该顶级评论的所有回复
            List<Comment> replies = commentRepository.findRepliesByParentId(comment.getCommentId(), 1, 50);
            List<CommentReplyResponse> replyItems = new ArrayList<>();
            for (Comment reply : replies) {
                replyItems.add(toReplyItem(reply));
            }
            item.setReplies(replyItems);
            items.add(item);
        }

        CommentPageResponse response = new CommentPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    public CommentPageResponse listReplies(Long parentCommentId, int page, int pageSize) {
        if (parentCommentId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "parentCommentId cannot be null");
        }
        if (!commentRepository.existsById(parentCommentId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "parent comment not found");
        }
        int safePage = page <= 0 ? 1 : page;
        int safePageSize = pageSize <= 0 ? 10 : pageSize;

        List<Comment> replies = commentRepository.findRepliesByParentId(parentCommentId, safePage, safePageSize);
        long total = commentRepository.countRepliesByParentId(parentCommentId);

        List<CommentListItemResponse> items = new ArrayList<>();
        for (Comment comment : replies) {
            items.add(toListItem(comment));
        }

        CommentPageResponse response = new CommentPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    @Transactional
    public void deleteComment(Long currentUserId, Long commentId) {
        User currentUser = requireUser(currentUserId);
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "comment not found"));
        if (!isOwner(currentUser, comment) && !isAdmin(currentUser)) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
        comment.markDeleted();
        commentRepository.save(comment);

        if (comment.getTargetType() == CommentTargetType.CONTENT && comment.getParentCommentId() == null) {
            contentRepository.decrementCommentCount(comment.getTargetId());
        }
    }

    @Override
    @Transactional
    public CommentLikeResponse likeComment(Long currentUserId, Long commentId) {
        User currentUser = requireUser(currentUserId);
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "comment not found"));
        if (!commentLikeRepository.existsByCommentIdAndUserId(commentId, currentUser.getUserId())) {
            commentLikeRepository.save(commentId, currentUser.getUserId());
            commentRepository.incrementLikeCount(commentId);
            comment.like(); // 内存同步，仅用于响应体
        }

        CommentLikeResponse response = new CommentLikeResponse();
        response.setCommentId(comment.getCommentId());
        response.setLikeCount(comment.getLikeCount());
        return response;
    }

    @Override
    @Transactional
    public CommentLikeResponse unlikeComment(Long currentUserId, Long commentId) {
        User currentUser = requireUser(currentUserId);
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "comment not found"));
        if (commentLikeRepository.existsByCommentIdAndUserId(commentId, currentUser.getUserId())) {
            commentLikeRepository.deleteByCommentIdAndUserId(commentId, currentUser.getUserId());
            commentRepository.decrementLikeCount(commentId);
            comment.unlike(); // 内存同步，仅用于响应体
        }

        CommentLikeResponse response = new CommentLikeResponse();
        response.setCommentId(comment.getCommentId());
        response.setLikeCount(comment.getLikeCount());
        return response;
    }

    private CommentListItemResponse toListItem(Comment comment) {
        CommentListItemResponse response = new CommentListItemResponse();
        response.setCommentId(comment.getCommentId());
        response.setTargetId(comment.getTargetId());
        response.setTargetType(comment.getTargetType().name());
        response.setAuthorId(comment.getAuthorId());
        response.setAuthorName(resolveAuthorName(comment.getAuthorId()));
        response.setText(buildDisplayText(comment));
        response.setLikeCount(comment.getLikeCount());
        response.setStatus(comment.getStatus().name());
        response.setCreatedDate(comment.getCreatedDate());
        response.setParentId(comment.getParentCommentId());

        response.setReplyCount(commentRepository.countRepliesByParentId(comment.getCommentId()));
        return response;
    }

    private CommentReplyResponse toReplyItem(Comment comment) {
        CommentReplyResponse response = new CommentReplyResponse();
        response.setCommentId(comment.getCommentId());
        response.setParentCommentId(comment.getParentCommentId());
        response.setAuthorId(comment.getAuthorId());
        response.setAuthorName(resolveAuthorName(comment.getAuthorId()));
        response.setText(buildDisplayText(comment));
        response.setLikeCount(comment.getLikeCount());
        response.setCreatedDate(comment.getCreatedDate());
        return response;
    }

    private String buildDisplayText(Comment comment) {
        if (comment.getStatus() == CommentStatus.DELETED) {
            return "";
        }
        return comment.getText();
    }

    private String resolveAuthorName(Long authorId) {
        return userRepository.findById(authorId).map(User::getNickname).orElse(null);
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "currentUserId cannot be null");
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void ensureCanComment(User user) {
        if (!user.canComment()) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
        }
    }

    private Long requireTargetId(Long targetId) {
        if (targetId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "targetId cannot be null");
        }
        return targetId;
    }

    private String validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new BusinessException(ErrorCode.COMMENT_CONTENT_BLANK);
        }
        if (text.trim().length() > MAX_TEXT_LENGTH) {
            throw new BusinessException(ErrorCode.COMMENT_CONTENT_TOO_LONG);
        }
        return text.trim();
    }

    private CommentTargetType parseTargetType(String targetType) {
        if (targetType == null || targetType.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "targetType cannot be blank");
        }
        try {
            return CommentTargetType.valueOf(targetType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "invalid targetType");
        }
    }

    private boolean isOwner(User user, Comment comment) {
        return user.getUserId() != null && user.getUserId().equals(comment.getAuthorId());
    }

    private boolean isAdmin(User user) {
        return user.getIdentity() == Identity.ADMIN;
    }
}
