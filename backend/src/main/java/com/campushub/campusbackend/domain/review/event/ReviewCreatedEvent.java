package com.campushub.campusbackend.domain.review.event;

import com.campushub.campusbackend.domain.common.event.DomainEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评价创建事件：当用户提交评价时发布，用于更改Order状态。
 * <p>
 */
public class ReviewCreatedEvent extends DomainEvent {
    private Long reviewId;
    private Long orderId;
    private Long fromUserId;
    private Long toUserId;
    private BigDecimal rating;
    private String comment;
    private LocalDateTime createdDate;

    public ReviewCreatedEvent(Long reviewId, Long orderId, Long fromUserId, Long toUserId,
                              BigDecimal rating, String comment, LocalDateTime createdDate) {
        super();
        this.reviewId = reviewId;
        this.orderId = orderId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.rating = rating;
        this.comment = comment;
        this.createdDate = createdDate;
    }

    public Long getReviewId() {
        return reviewId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getFromUserId() {
        return fromUserId;
    }

    public Long getToUserId() {
        return toUserId;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }
    
    public LocalDateTime getCreatedDate() {
        return createdDate;
    }
}
