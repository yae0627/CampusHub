package com.campushub.campusbackend.application.order.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单详情响应。
 */
public class OrderDetailResponse {
    private Long orderId;
    private Long demandId;
    private String demandTitle;
    private BigDecimal reward;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdDate;
    private LocalDateTime deadline;
    private LocalDateTime completedDate;
    private LocalDateTime pendingReviewDate;
    private String publisherId;
    private String publisherName;
    private String takerId;
    private String takerName;
    private boolean myCancel;
    private boolean peerCancel;
    private boolean myComplete;
    private boolean peerComplete;
    private boolean myReviewed;
    private boolean peerReviewed;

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

    public String getDemandTitle() {
        return demandTitle;
    }

    public void setDemandTitle(String demandTitle) {
        this.demandTitle = demandTitle;
    }

    public BigDecimal getReward() {
        return reward;
    }

    public void setReward(BigDecimal reward) {
        this.reward = reward;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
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

    public String getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(String publisherId) {
        this.publisherId = publisherId;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public String getTakerId() {
        return takerId;
    }

    public void setTakerId(String takerId) {
        this.takerId = takerId;
    }

    public String getTakerName() {
        return takerName;
    }

    public void setTakerName(String takerName) {
        this.takerName = takerName;
    }

    public boolean isMyCancel() {
        return myCancel;
    }

    public void setMyCancel(boolean myCancel) {
        this.myCancel = myCancel;
    }

    public boolean isPeerCancel() {
        return peerCancel;
    }

    public void setPeerCancel(boolean peerCancel) {
        this.peerCancel = peerCancel;
    }

    public boolean isMyComplete() {
        return myComplete;
    }

    public void setMyComplete(boolean myComplete) {
        this.myComplete = myComplete;
    }

    public boolean isPeerComplete() {
        return peerComplete;
    }

    public void setPeerComplete(boolean peerComplete) {
        this.peerComplete = peerComplete;
    }

    public boolean isMyReviewed() {
        return myReviewed;
    }

    public void setMyReviewed(boolean myReviewed) {
        this.myReviewed = myReviewed;
    }

    public boolean isPeerReviewed() {
        return peerReviewed;
    }

    public void setPeerReviewed(boolean peerReviewed) {
        this.peerReviewed = peerReviewed;
    }
}
