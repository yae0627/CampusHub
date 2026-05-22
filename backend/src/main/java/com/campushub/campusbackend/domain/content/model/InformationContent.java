package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentType;

/**
 * 资讯内容领域实体。
 */
public class InformationContent extends Content {
    private Long likeCount;
    private Long commentCount;

    public InformationContent() {
        super(ContentType.INFORMATION);
        this.likeCount = 0L;
        this.commentCount = 0L;
    }

    public void incrementLikeCount() {
        this.likeCount = (likeCount == null ? 0L : likeCount) + 1;
    }

    public void decrementLikeCount() {
        long current = likeCount == null ? 0L : likeCount;
        this.likeCount = Math.max(0L, current - 1);
    }

    public void incrementCommentCount() {
        this.commentCount = (commentCount == null ? 0L : commentCount) + 1;
    }

    public void decrementCommentCount() {
        long current = commentCount == null ? 0L : commentCount;
        this.commentCount = Math.max(0L, current - 1);
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount == null ? 0L : likeCount;
    }

    public Long getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Long commentCount) {
        this.commentCount = commentCount == null ? 0L : commentCount;
    }
}

