package com.campushub.campusbackend.application.review.impl;

import com.campushub.campusbackend.domain.review.event.ReviewCreatedEvent;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.application.review.dto.request.CreateReviewRequest;
import com.campushub.campusbackend.application.review.dto.request.UpdateReviewRequest;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.dto.response.ReviewItemResponse;
import com.campushub.campusbackend.application.review.service.ReviewApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.review.repository.ReviewRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 评价应用服务实现。
 */
@Service
public class ReviewApplicationServiceImpl implements ReviewApplicationService {

    private static final int COMMENT_MAX_LENGTH = 500;

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DomainEventPublisher domainEventPublisher;

    public ReviewApplicationServiceImpl(
        ReviewRepository reviewRepository,
        OrderRepository orderRepository,
        UserRepository userRepository,
        DomainEventPublisher domainEventPublisher
    ) {
        this.reviewRepository = Objects.requireNonNull(reviewRepository, "reviewRepository cannot be null");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.domainEventPublisher = Objects.requireNonNull(domainEventPublisher, "domainEventPublisher cannot be null");
    }

    @Override
    @Transactional
    public CreateReviewResponse createReview(Long currentUserId, CreateReviewRequest request) {
        requireUser(currentUserId);
        validateRequest(request);

        Order order = orderRepository.findById(request.getOrderId())
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (order.getStatus() != OrderStatus.PENDING_REVIEW) {
            throw new BusinessException(ErrorCode.ORDER_NOT_COMPLETED);
        }
        if (!order.isOrderParty(currentUserId)) {
            throw new BusinessException(ErrorCode.REVIEW_ACCESS_DENIED);
        }

        Long toUserId = order.getClientId().equals(currentUserId)
            ? order.getProviderId()
            : order.getClientId();

        if (reviewRepository.existsByOrderIdAndFromUserIdAndToUserId(
            request.getOrderId(), currentUserId, toUserId)) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_EVALUATED);
        }

        String comment = validateComment(request.getContent());

        Review review = new Review(request.getOrderId(), currentUserId, toUserId, request.getScore(), comment);
        reviewRepository.save(review);
        domainEventPublisher.publish(
            new ReviewCreatedEvent(
                review.getReviewId(),
                review.getOrderId(),
                review.getFromUserId(),
                review.getToUserId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedDate()
            ));

        CreateReviewResponse response = new CreateReviewResponse();
        response.setReviewId(review.getReviewId());
        response.setOrderId(review.getOrderId());
        response.setScore(review.getRating());
        response.setContent(review.getComment());
        response.setCreatedDate(review.getCreatedDate());
        return response;
    }

    @Override
    public List<ReviewItemResponse> getOrderReviews(Long currentUserId, Long orderId) {
        requireUser(currentUserId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.isOrderParty(currentUserId)) {
            throw new BusinessException(ErrorCode.REVIEW_ACCESS_DENIED);
        }

        List<Review> reviews = reviewRepository.findActiveByOrderId(orderId);
        boolean allReviewed = reviews.size() >= 2;

        List<ReviewItemResponse> items = new ArrayList<>();
        for (Review review : reviews) {
            items.add(toItemResponse(review, currentUserId, allReviewed));
        }
        return items;
    }

    @Override
    @Transactional
    public void updateReview(Long currentUserId, Long reviewId, UpdateReviewRequest request) {
        requireUser(currentUserId);
        validateUpdateRequest(request);

        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));

        if (!Objects.equals(currentUserId, review.getFromUserId())) {
            throw new BusinessException(ErrorCode.REVIEW_ACCESS_DENIED);
        }
        if (review.getStatus() == ReviewStatus.DELETED) {
            throw new BusinessException(ErrorCode.REVIEW_DELETED);
        }

        BigDecimal rating = request.getScore() != null
            ? request.getScore()
            : review.getRating();
        String comment = request.getContent() != null
            ? validateComment(request.getContent())
            : review.getComment();

        review.updateReview(rating, comment);
        reviewRepository.save(review);
    }

    @Override
    @Transactional
    public void deleteReview(Long currentUserId, Long reviewId) {
        requireUser(currentUserId);
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));

        if (!Objects.equals(currentUserId, review.getFromUserId())) {
            throw new BusinessException(ErrorCode.REVIEW_ACCESS_DENIED);
        }

        review.deleteReview();
        reviewRepository.save(review);
    }

    private ReviewItemResponse toItemResponse(Review review, Long currentUserId, boolean allReviewed) {
        ReviewItemResponse item = new ReviewItemResponse();
        item.setReviewId(review.getReviewId());
        item.setOrderId(review.getOrderId());
        item.setFromUserId(String.valueOf(review.getFromUserId()));
        item.setFromUserName(resolveUserName(review.getFromUserId()));
        item.setCreatedDate(review.getCreatedDate());

        boolean isOwn = Objects.equals(currentUserId, review.getFromUserId());
        if (isOwn || allReviewed) {
            item.setScore(review.getRating());
            item.setContent(review.getComment());
        } else {
            item.setScore(null);
            item.setContent(null);
        }
        return item;
    }

    private String validateComment(String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.REVIEW_CONTENT_BLANK);
        }
        String trimmed = content.trim();
        if (trimmed.length() > COMMENT_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.REVIEW_CONTENT_TOO_LONG);
        }
        return trimmed;
    }

    private void validateRequest(CreateReviewRequest request) {
        if (request == null || request.getOrderId() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "orderId 不能为空");
        }
    }

    private void validateUpdateRequest(UpdateReviewRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request 不能为空");
        }
        if (request.getScore() == null && (request.getContent() == null || request.getContent().isBlank())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "评分和内容至少需要提供一个");
        }
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_MISSING);
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private String resolveUserName(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId).map(User::getNickname).orElse(null);
    }
}
