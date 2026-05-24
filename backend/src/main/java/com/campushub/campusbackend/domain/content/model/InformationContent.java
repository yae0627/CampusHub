package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentType;

/**
 * 资讯内容领域实体。
 */
public class InformationContent extends Content {
    private Long likeCount;
    private Long commentCount;

    /**
     * 创建资讯内容实例，初始点赞数和评论数为0。
     */
    public InformationContent() {
        super(ContentType.INFORMATION);
        this.likeCount = 0L;
        this.commentCount = 0L;
    }

    /**
     * 点赞数加一。
     */
    public void incrementLikeCount() {
        this.likeCount = (likeCount == null ? 0L : likeCount) + 1;
    }

    /**
     * 点赞数减一，最低为0。
     */
    public void decrementLikeCount() {
        long current = likeCount == null ? 0L : likeCount;
        this.likeCount = Math.max(0L, current - 1);
    }

    /**
     * 评论数加一。
     */
    public void incrementCommentCount() {
        this.commentCount = (commentCount == null ? 0L : commentCount) + 1;
    }

    /**
     * 评论数减一，最低为0。
     */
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

