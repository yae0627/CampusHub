package com.campushub.campusbackend.domain.review.model;

import com.campushub.campusbackend.domain.review.enums.ReviewStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Review 领域模型：代表订单完成后一方对另一方的评价记录。
 *
 * 约束条件：
 * - 一个订单内，同一对 (fromUserId, toUserId) 只能有一个评价记录（通过数据库 UNIQUE 约束保证）
 * - 评分必须在 1-5 之间
 * - 删除操作为逻辑删除，仅将状态改为 DELETED，不物理删除数据
 * - 评价创建后不可修改创建者、订单、评分者、被评价者信息，仅可修改评分和评论内容
 */
public class Review {

    private Long reviewId;
    private Long orderId;
    private Long fromUserId;
    private Long toUserId;
    private BigDecimal rating;
    private String comment;
    private ReviewStatus status;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private Long version;  // 乐观锁字段，防止并发修改

    /**
     * 无参构造函数，用于 ORM 框架的反射创建。
     */
    public Review() {
    }

    /**
     * 创建新的评价记录。
     *
     * @param orderId 订单 ID
     * @param fromUserId 评价者用户 ID
     * @param toUserId 被评价者用户 ID
     * @param rating 评分，1-5
     * @param comment 评价内容
     * @throws IllegalArgumentException 如果评分不在 1-5 范围内
     */
    public Review(Long orderId, Long fromUserId, Long toUserId, BigDecimal rating, String comment) {
        if (!isValidRating(rating)) {
            throw new IllegalArgumentException("评分必须在 1-5 之间，当前评分: " + rating);
        }
        if (fromUserId.equals(toUserId)) {
            throw new IllegalArgumentException("评价者和被评价者不能相同");
        }
        this.orderId = orderId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.rating = rating;
        this.comment = comment;
        this.status = ReviewStatus.ACTIVE;
        this.createdDate = LocalDateTime.now();
        this.updatedDate = LocalDateTime.now();
        this.version = 0L;
    }

    /**
     * 判断评分是否合法（1-5）。
     *
     * @param rating 评分值
     * @return true 如果评分在 1-5 范围内，否则 false
     */
    public boolean isValidRating(BigDecimal rating) {
        return rating != null && rating.compareTo(BigDecimal.ZERO) >= 0 && rating.compareTo(BigDecimal.valueOf(5)) <= 0;
    }

    /**
     * 更新评价内容（评分和评论）。
     * 仅当评价状态为 ACTIVE 时才能更新。
     *
     * @param newRating 新评分
     * @param newComment 新评论内容
     * @throws IllegalStateException 如果评价已被删除
     * @throws IllegalArgumentException 如果新评分不合法
     */
    public void updateReview(BigDecimal newRating, String newComment) {
        if (this.status == ReviewStatus.DELETED) {
            throw new IllegalStateException("已删除的评价不能更新");
        }
        if (!isValidRating(newRating)) {
            throw new IllegalArgumentException("评分必须在 0.0-5.0 之间，当前评分: " + newRating);
        }
        this.rating = newRating;
        this.comment = newComment;
        this.updatedDate = LocalDateTime.now();
    }

    /**
     * 删除评价（逻辑删除，仅将状态改为 DELETED）。
     * 仅当评价状态为 ACTIVE 时才能删除。
     *
     * @throws IllegalStateException 如果评价已被删除
     */
    public void deleteReview() {
        if (this.status == ReviewStatus.DELETED) {
            throw new IllegalStateException("评价已经被删除");
        }
        this.status = ReviewStatus.DELETED;
        this.updatedDate = LocalDateTime.now();
    }

    // ======================== Getters & Setters ========================

    public Long getReviewId() {
        return reviewId;
    }

    public void setReviewId(Long reviewId) {
        this.reviewId = reviewId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getFromUserId() {
        return fromUserId;
    }

    public void setFromUserId(Long fromUserId) {
        this.fromUserId = fromUserId;
    }

    public Long getToUserId() {
        return toUserId;
    }

    public void setToUserId(Long toUserId) {
        this.toUserId = toUserId;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public void setStatus(ReviewStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
