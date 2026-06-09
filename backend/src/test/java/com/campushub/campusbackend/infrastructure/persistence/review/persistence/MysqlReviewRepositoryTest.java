package com.campushub.campusbackend.infrastructure.persistence.review.persistence;

import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.review.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(MysqlReviewRepository.class)
class MysqlReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    private Review savedReview;

    @BeforeEach
    void setUp() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(4), "Good job");
        reviewRepository.save(review);
        savedReview = review;
    }

    @Test
    void save_shouldPersistWithId() {
        assertNotNull(savedReview.getReviewId());
        assertEquals(100L, savedReview.getOrderId());
        assertEquals(BigDecimal.valueOf(4), savedReview.getRating());
        assertEquals(ReviewStatus.ACTIVE, savedReview.getStatus());
    }

    @Test
    void findById_shouldReturnReview() {
        Optional<Review> result = reviewRepository.findById(savedReview.getReviewId());

        assertTrue(result.isPresent());
        assertEquals("Good job", result.get().getComment());
    }

    @Test
    void findByOrderId_shouldReturnAll() {
        List<Review> reviews = reviewRepository.findByOrderId(100L);
        assertFalse(reviews.isEmpty());
    }

    @Test
    void findActiveByOrderId_shouldReturnActiveOnly() {
        List<Review> activeList = reviewRepository.findActiveByOrderId(100L);
        assertEquals(1, activeList.size());

        savedReview.deleteReview();
        reviewRepository.save(savedReview);

        List<Review> afterDelete = reviewRepository.findActiveByOrderId(100L);
        assertTrue(afterDelete.isEmpty());
    }

    @Test
    void existsByOrderIdAndFromUserIdAndToUserId_shouldReturnTrue() {
        assertTrue(reviewRepository.existsByOrderIdAndFromUserIdAndToUserId(100L, 10L, 20L));
    }

    @Test
    void findByFromUserId_shouldReturnReviews() {
        var page = reviewRepository.findByFromUserId(10L, PageRequest.of(0, 10));
        assertFalse(page.getContent().isEmpty());
        assertEquals(10L, page.getContent().get(0).getFromUserId());
    }

    @Test
    void findByToUserId_shouldReturnReviews() {
        var page = reviewRepository.findByToUserId(20L, PageRequest.of(0, 10));
        assertFalse(page.getContent().isEmpty());
        assertEquals(20L, page.getContent().get(0).getToUserId());
    }

    @Test
    void countByToUserIdAndStatus_shouldReturnCount() {
        long count = reviewRepository.countByToUserIdAndStatus(20L, ReviewStatus.ACTIVE);
        assertEquals(1, count);
    }

    @Test
    void updateReviewRatingAndCommentWithVersion_shouldUpdate() {
        Review loaded = reviewRepository.findById(savedReview.getReviewId()).orElseThrow();
        int rows = reviewRepository.updateReviewRatingAndCommentWithVersion(
            loaded.getReviewId(), BigDecimal.valueOf(5), "Excellent!", loaded.getVersion());

        assertEquals(1, rows);
    }

    @Test
    void deleteReviewWithVersion_shouldSoftDelete() {
        Review loaded = reviewRepository.findById(savedReview.getReviewId()).orElseThrow();
        int rows = reviewRepository.deleteReviewWithVersion(loaded.getReviewId(), loaded.getVersion());

        assertEquals(1, rows);
        assertTrue(reviewRepository.findActiveByOrderId(100L).isEmpty());
    }
}
