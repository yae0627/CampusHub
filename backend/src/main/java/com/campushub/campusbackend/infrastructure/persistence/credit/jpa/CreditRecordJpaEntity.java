package com.campushub.campusbackend.infrastructure.persistence.credit.jpa;

import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 信用变动记录表 JPA 实体映射。
 */
@Entity
@Table(name = "credit_records", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_created_date", columnList = "created_date")
})
public class CreditRecordJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "delta", nullable = false)
    private Double delta;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false)
    private CreditChangeType reason;

    @Column(name = "related_id")
    private Long relatedId;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

    // Getters and Setters

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Double getDelta() {
        return delta;
    }

    public void setDelta(Double delta) {
        this.delta = delta;
    }

    public CreditChangeType getReason() {
        return reason;
    }

    public void setReason(CreditChangeType reason) {
        this.reason = reason;
    }

    public Long getRelatedId() {
        return relatedId;
    }

    public void setRelatedId(Long relatedId) {
        this.relatedId = relatedId;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
}
