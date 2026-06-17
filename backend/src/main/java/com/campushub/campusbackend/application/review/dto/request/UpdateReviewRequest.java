package com.campushub.campusbackend.application.review.dto.request;

import java.math.BigDecimal;

/**
 * 修改评价请求参数。
 */
public class UpdateReviewRequest {
    private BigDecimal score;
    private String content;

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
