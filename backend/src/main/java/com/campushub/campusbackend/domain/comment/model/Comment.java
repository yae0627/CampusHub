package com.campushub.campusbackend.domain.comment.model;

import com.campushub.campusbackend.domain.comment.enums.CommentStatus;
import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 评论领域实体。
 */
public class Comment {
    private Long commentId;
    private CommentTargetType targetType;
    private Long targetId;
    private Long authorId;
    private Long parentCommentId;
    private String text;
    private Long likeCount;
    private CommentStatus status;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;

    /**
     * 创建评论实例，默认为正常状态。
     */
    public Comment() {
        this.likeCount = 0L;
        this.status = CommentStatus.ACTIVE;
        this.createdDate = LocalDateTime.now();
        this.updatedDate = LocalDateTime.now();
    }

    /**
     * 静态工厂方法，创建指定参数的评论。
     *
     * @param targetType 评论目标类型
     * @param targetId 评论目标ID
     * @param authorId 评论作者ID
     * @param parentCommentId 父评论ID，可为空表示顶级评论
     * @param text 评论内容
     * @return 新创建的评论实例
     */
    public static Comment create(CommentTargetType targetType, Long targetId, Long authorId, Long parentCommentId, String text) {
        Comment comment = new Comment();
        comment.setTargetType(targetType);
        comment.setTargetId(targetId);
        comment.setAuthorId(authorId);
        comment.setParentCommentId(parentCommentId);
        comment.setText(text);
        return comment;
    }

    /**
     * 点赞数加一。
     */
    public void like() {
        this.likeCount = (likeCount == null ? 0L : likeCount) + 1;
        touchUpdatedDate();
    }

    /**
     * 点赞数减一，最低为0。
     */
    public void unlike() {
        this.likeCount = (likeCount == null ? 0L : Math.max(0, likeCount - 1));
        touchUpdatedDate();
    }

    /**
     * 标记为已删除，同时更新修改时间。
     */
    public void markDeleted() {
        this.status = CommentStatus.DELETED;
        touchUpdatedDate();
    }

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }

    public CommentTargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(CommentTargetType targetType) {
        this.targetType = Objects.requireNonNull(targetType, "targetType cannot be null");
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = Objects.requireNonNull(targetId, "targetId cannot be null");
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = Objects.requireNonNull(authorId, "authorId cannot be null");
    }

    public Long getParentCommentId() {
        return parentCommentId;
    }

    public void setParentCommentId(Long parentCommentId) {
        this.parentCommentId = parentCommentId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = requireNonBlank(text, "text");
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount == null ? 0L : likeCount;
    }

    public CommentStatus getStatus() {
        return status;
    }

    public void setStatus(CommentStatus status) {
        this.status = status == null ? CommentStatus.ACTIVE : status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
    }

    private void touchUpdatedDate() {
        this.updatedDate = LocalDateTime.now();
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value;
    }
}

