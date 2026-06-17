package com.campushub.campusbackend.infrastructure.persistence.review.persistence;

import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.review.repository.ReviewRepository;
import com.campushub.campusbackend.infrastructure.persistence.review.jpa.ReviewJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.review.jpa.SpringDataReviewJpaRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * Review 仓储实现，基于 MySQL + JPA。
 * 负责将 Review 领域模型与 ReviewJpaEntity 进行双向映射。
 */
@Repository
public class MysqlReviewRepository implements ReviewRepository {

    private final SpringDataReviewJpaRepository jpaRepository;

    public MysqlReviewRepository(SpringDataReviewJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Review> findById(Long reviewId) {
        return jpaRepository.findById(reviewId)
            .map(this::toDomain);
    }

    @Override
    public List<Review> findByOrderId(Long orderId) {
        return jpaRepository.findByOrderId(orderId)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public List<Review> findActiveByOrderId(Long orderId) {
        return jpaRepository.findByOrderIdAndStatus(orderId, ReviewStatus.ACTIVE)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public boolean existsByOrderIdAndFromUserIdAndToUserId(Long orderId, Long fromUserId,
                                                           Long toUserId) {
        return jpaRepository.existsByOrderIdAndFromUserIdAndToUserId(orderId, fromUserId,
            toUserId);
    }

    @Override
    public Page<Review> findByFromUserId(Long fromUserId, Pageable pageable) {
        return jpaRepository.findByFromUserId(fromUserId, pageable)
            .map(this::toDomain);
    }

    @Override
    public Page<Review> findByToUserId(Long toUserId, Pageable pageable) {
        return jpaRepository.findByToUserId(toUserId, pageable)
            .map(this::toDomain);
    }

    @Override
    public long countByToUserIdAndStatus(Long toUserId, ReviewStatus status) {
        return jpaRepository.countByToUserIdAndStatus(toUserId, status);
    }

    @Override
    public void save(Review review) {
        ReviewJpaEntity entity = toEntity(review);
        ReviewJpaEntity saved = jpaRepository.save(entity);
        review.setReviewId(saved.getReviewId());
    }

    @Override
    public void deleteById(Long reviewId) {
        jpaRepository.deleteById(reviewId);
    }

    @Override
    public boolean existsById(Long reviewId) {
        return jpaRepository.existsById(reviewId);
    }

    @Override
    public int updateReviewRatingAndCommentWithVersion(Long reviewId, BigDecimal newRating,
                                                        String newComment, Long expectedVersion) {
        return jpaRepository.updateReviewRatingAndCommentWithVersion(
            reviewId, newRating, newComment, expectedVersion, ReviewStatus.ACTIVE);
    }

    @Override
    public int deleteReviewWithVersion(Long reviewId, Long expectedVersion) {
        return jpaRepository.deleteReviewWithVersion(reviewId, expectedVersion);
    }

    /**
     * 将 ReviewJpaEntity 映射为 Review 领域模型。
     */
    private Review toDomain(ReviewJpaEntity entity) {
        Review review = new Review(
            entity.getOrderId(),
            entity.getFromUserId(),
            entity.getToUserId(),
            entity.getRating(),
            entity.getComment()
        );
        review.setReviewId(entity.getReviewId());
        review.setStatus(entity.getStatus());
        review.setCreatedDate(entity.getCreatedDate());
        review.setUpdatedDate(entity.getUpdatedDate());
        review.setVersion(entity.getVersion());
        return review;
    }

    /**
     * 将 Review 领域模型映射为 ReviewJpaEntity。
     */
    private ReviewJpaEntity toEntity(Review review) {
        ReviewJpaEntity entity = new ReviewJpaEntity(
            review.getOrderId(),
            review.getFromUserId(),
            review.getToUserId(),
            review.getRating(),
            review.getComment(),
            review.getStatus(),
            review.getCreatedDate(),
            review.getUpdatedDate()
        );
        entity.setReviewId(review.getReviewId());
        entity.setVersion(review.getVersion());
        return entity;
    }
}
