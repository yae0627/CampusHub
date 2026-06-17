package com.campushub.campusbackend.infrastructure.persistence.order.jpa;

import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单表 JPA 实体映射。
 */
@Entity
@Table(name = "orders")
public class OrderJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "demand_id", nullable = false)
    private Long demandId;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "provider_id")
    private Long providerId;

    @Column(name = "reward", precision = 10, scale = 2)
    private BigDecimal reward;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private OrderStatus status;

    @Column(name = "complete_flag", nullable = false)
    private int completeFlag;

    @Column(name = "cancel_flag", nullable = false)
    private int cancelFlag;

    @Column(name = "pending_review_flag", nullable = false)
    private int pendingReviewFlag;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

    @Column(name = "accepted_date")
    private LocalDateTime acceptedDate;

    @Column(name = "completed_date")
    private LocalDateTime completedDate;

    @Column(name = "pending_review_date")
    private LocalDateTime pendingReviewDate;

    @Column(name = "canceled_date")
    private LocalDateTime canceledDate;

    @Version
    @Column(name = "version")
    private Long version;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getDemandId() {
        return demandId;
    }

    public void setDemandId(Long demandId) {
        this.demandId = demandId;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Long getProviderId() {
        return providerId;
    }

    public void setProviderId(Long providerId) {
        this.providerId = providerId;
    }

    public BigDecimal getReward() {
        return reward;
    }

    public void setReward(BigDecimal reward) {
        this.reward = reward;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public int getCompleteFlag() {
        return completeFlag;
    }

    public void setCompleteFlag(int completeFlag) {
        this.completeFlag = completeFlag;
    }

    public int getCancelFlag() {
        return cancelFlag;
    }

    public void setCancelFlag(int cancelFlag) {
        this.cancelFlag = cancelFlag;
    }

    public int getPendingReviewFlag() {
        return pendingReviewFlag;
    }

    public void setPendingReviewFlag(int pendingReviewFlag) {
        this.pendingReviewFlag = pendingReviewFlag;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getAcceptedDate() {
        return acceptedDate;
    }

    public void setAcceptedDate(LocalDateTime acceptedDate) {
        this.acceptedDate = acceptedDate;
    }

    public LocalDateTime getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDateTime completedDate) {
        this.completedDate = completedDate;
    }

    public LocalDateTime getPendingReviewDate() {
        return pendingReviewDate;
    }

    public void setPendingReviewDate(LocalDateTime pendingReviewDate) {
        this.pendingReviewDate = pendingReviewDate;
    }

    public LocalDateTime getCanceledDate() {
        return canceledDate;
    }

    public void setCanceledDate(LocalDateTime canceledDate) {
        this.canceledDate = canceledDate;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
