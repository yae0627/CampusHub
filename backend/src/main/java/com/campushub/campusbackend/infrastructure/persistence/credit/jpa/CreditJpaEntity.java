package com.campushub.campusbackend.infrastructure.persistence.credit.jpa;

import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 信用信息表 JPA 实体映射。
 */
@Entity
@Table(name = "credits")
public class CreditJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "credit_id")
    private Long creditId;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "credit_score", nullable = false)
    private Double creditScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false)
    private CreditLevel level;

    @Column(name = "violation_count", nullable = false)
    private Integer violationCount;

    @Column(name = "updated_date", nullable = false)
    private LocalDateTime updatedDate;

    // Getters and Setters

    public Long getCreditId() {
        return creditId;
    }

    public void setCreditId(Long creditId) {
        this.creditId = creditId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Double getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Double creditScore) {
        this.creditScore = creditScore;
    }

    public CreditLevel getLevel() {
        return level;
    }

    public void setLevel(CreditLevel level) {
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
