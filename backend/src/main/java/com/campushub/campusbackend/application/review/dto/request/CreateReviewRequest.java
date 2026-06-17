package com.campushub.campusbackend.application.review.dto.request;

import java.math.BigDecimal;

/**
 * 提交评价请求参数。
 */
public class CreateReviewRequest {
    private Long orderId;
    private BigDecimal score;
    private String content;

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
}
