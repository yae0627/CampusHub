package com.campushub.campusbackend.application.credit.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户信用信息响应数据。
 */
public class CreditResponse {
    private Long userId;
    private BigDecimal creditScore;
    private String level;
    private Integer violationCount;
    private LocalDateTime updatedDate;

    public CreditResponse() {
    }

    public CreditResponse(Long userId, BigDecimal creditScore, String level, 
                         Integer violationCount, LocalDateTime updatedDate) {
        this.userId = userId;
        this.creditScore = creditScore;
        this.level = level;
        this.violationCount = violationCount;
        this.updatedDate = updatedDate;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public BigDecimal getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(BigDecimal creditScore) {
        this.creditScore = creditScore;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public Integer getViolationCount() {
        return violationCount;
    }

    public void setViolationCount(Integer violationCount) {
        this.violationCount = violationCount;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }
}
