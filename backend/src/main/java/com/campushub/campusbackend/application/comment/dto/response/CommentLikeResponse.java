package com.campushub.campusbackend.application.comment.dto.response;

/**
 * 评论点赞响应。
 */
public class CommentLikeResponse {
    private Long commentId;
    private Long likeCount;

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount;
    }
}

