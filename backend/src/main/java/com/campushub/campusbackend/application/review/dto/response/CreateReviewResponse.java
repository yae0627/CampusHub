package com.campushub.campusbackend.application.review.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 提交评价响应数据。
 */
public class CreateReviewResponse {
    private Long reviewId;
    private Long orderId;
    private BigDecimal score;
    private String content;
    private LocalDateTime createdDate;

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

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
}
