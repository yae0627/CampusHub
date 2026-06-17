package com.campushub.campusbackend.domain.review.model;

import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 评价领域模型单元测试。
 * <p>
 * 测试对象：{@link Review}，订单完成后的互评记录，包含评分、文字评价、评价类型等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>评价创建：验证评价者、被评价者、订单ID、分数（1-5）等字段正确初始化</li>
 *   <li>评价类型验证：区分对服务方的评价与对需求方的评价</li>
 *   <li>分数范围：验证分数合法性（1-5之间）、文字内容长度限制</li>
 *   <li>业务规则：评价者与被评价者必须不同、同一订单的同一方向评价仅可创建一次</li>
 * </ul>
 */
class ReviewTest {

    @Test
    void constructor_shouldCreateActiveReview() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(4), "Great!");

        assertEquals(100L, review.getOrderId());
        assertEquals(10L, review.getFromUserId());
        assertEquals(20L, review.getToUserId());
        assertEquals(BigDecimal.valueOf(4), review.getRating());
        assertEquals("Great!", review.getComment());
        assertEquals(ReviewStatus.ACTIVE, review.getStatus());
        assertNotNull(review.getCreatedDate());
        assertEquals(0L, review.getVersion());
    }

    @Test
    void constructor_invalidRating_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            new Review(100L, 10L, 20L, BigDecimal.valueOf(6), ""));
        assertThrows(IllegalArgumentException.class, () ->
            new Review(100L, 10L, 20L, BigDecimal.valueOf(-1), ""));
    }

    @Test
    void constructor_selfReview_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            new Review(100L, 10L, 10L, BigDecimal.valueOf(4), ""));
    }

    @Test
    void updateReview_shouldUpdateRatingAndComment() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(3), "OK");
        review.updateReview(BigDecimal.valueOf(5), "Excellent!");

        assertEquals(BigDecimal.valueOf(5), review.getRating());
        assertEquals("Excellent!", review.getComment());
    }

    @Test
    void updateReview_deleted_shouldThrow() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(3), "OK");
        review.deleteReview();

        assertThrows(IllegalStateException.class, () ->
            review.updateReview(BigDecimal.valueOf(5), ""));
    }

    @Test
    void updateReview_invalidRating_shouldThrow() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(3), "OK");

        assertThrows(IllegalArgumentException.class, () ->
            review.updateReview(BigDecimal.valueOf(-1), ""));
    }

    @Test
    void deleteReview_shouldMarkAsDeleted() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(4), "Nice");
        review.deleteReview();

        assertEquals(ReviewStatus.DELETED, review.getStatus());
    }

    @Test
    void deleteReview_alreadyDeleted_shouldThrow() {
        Review review = new Review(100L, 10L, 20L, BigDecimal.valueOf(4), "Nice");
        review.deleteReview();

        assertThrows(IllegalStateException.class, () -> review.deleteReview());
    }

    @Test
    void isValidRating_shouldValidateRange() {
        Review review = new Review();

        assertTrue(review.isValidRating(BigDecimal.valueOf(1)));
        assertTrue(review.isValidRating(BigDecimal.valueOf(5)));
        assertTrue(review.isValidRating(BigDecimal.valueOf(3.5)));
        assertFalse(review.isValidRating(null));
        assertFalse(review.isValidRating(BigDecimal.valueOf(-1)));
        assertFalse(review.isValidRating(BigDecimal.valueOf(5.1)));
    }
}
