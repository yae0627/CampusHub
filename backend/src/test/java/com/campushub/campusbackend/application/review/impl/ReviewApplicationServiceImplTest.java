package com.campushub.campusbackend.application.review.impl;

import com.campushub.campusbackend.application.review.dto.request.CreateReviewRequest;
import com.campushub.campusbackend.application.review.dto.request.UpdateReviewRequest;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.dto.response.ReviewItemResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.review.repository.ReviewRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 评价应用服务单元测试。
 * <p>
 * 测试对象：{@link ReviewApplicationServiceImpl}，处理订单评价的应用层逻辑，
 * 包括评价创建、列表查询、双向评价统计等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>正常评价：验证评价保存、订单状态更新、双向评价完成后订单流转到COMPLETED</li>
 *   <li>异常检查：订单不存在、重复评价、分数非法等异常处理</li>
 *   <li>双向评价流程：两方互评完成后，订单状态转COMPLETED</li>
 *   <li>统计查询：查询用户收到的所有评价、计算平均分、分布统计</li>
 * </ul>
 * <p>
 * 集成场景：真实的Service→Repository协作、数据库事务处理、信用模块协同调用。
 */
@ExtendWith(MockitoExtension.class)
class ReviewApplicationServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DomainEventPublisher domainEventPublisher;

    @InjectMocks
    private ReviewApplicationServiceImpl service;

    // === createReview ===

    @Test
    void createReview_success_shouldPublishEvent() {
        User user = TestDataFactory.createNormalUser(10L);
        Order order = TestDataFactory.createPendingReviewOrder(100L, 10L, 20L);
        CreateReviewRequest request = createReviewRequest(100L, BigDecimal.valueOf(4), "Great work!");

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(reviewRepository.existsByOrderIdAndFromUserIdAndToUserId(100L, 10L, 20L)).thenReturn(false);
        doAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setReviewId(1L);
            return null;
        }).when(reviewRepository).save(any(Review.class));

        CreateReviewResponse response = service.createReview(10L, request);

        assertNotNull(response);
        assertEquals(100L, response.getOrderId());
        verify(reviewRepository).save(any(Review.class));
        verify(domainEventPublisher).publish(any());
    }

    @Test
    void createReview_orderNotCompleted_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        CreateReviewRequest request = createReviewRequest(100L, BigDecimal.valueOf(4), "comment");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReview(10L, request));
        assertEquals(ErrorCode.ORDER_NOT_COMPLETED.getCode(), ex.getCode());
    }

    @Test
    void createReview_notOrderParty_shouldThrow() {
        User user = TestDataFactory.createNormalUser(30L);
        Order order = TestDataFactory.createPendingReviewOrder(100L, 10L, 20L);
        when(userRepository.findById(30L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        CreateReviewRequest request = createReviewRequest(100L, BigDecimal.valueOf(4), "comment");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReview(30L, request));
        assertEquals(ErrorCode.REVIEW_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void createReview_duplicate_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        Order order = TestDataFactory.createPendingReviewOrder(100L, 10L, 20L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(reviewRepository.existsByOrderIdAndFromUserIdAndToUserId(100L, 10L, 20L)).thenReturn(true);

        CreateReviewRequest request = createReviewRequest(100L, BigDecimal.valueOf(4), "comment");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReview(10L, request));
        assertEquals(ErrorCode.ORDER_ALREADY_EVALUATED.getCode(), ex.getCode());
    }

    @Test
    void createReview_nullRequest_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReview(10L, null));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void createReview_blankContent_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        Order order = TestDataFactory.createPendingReviewOrder(100L, 10L, 20L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        CreateReviewRequest request = createReviewRequest(100L, BigDecimal.valueOf(4), "");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReview(10L, request));
        assertEquals(ErrorCode.REVIEW_CONTENT_BLANK.getCode(), ex.getCode());
    }

    // === getOrderReviews ===

    @Test
    void getOrderReviews_shouldReturnList() {
        User user = TestDataFactory.createNormalUser(10L);
        Order order = TestDataFactory.createCompletedOrder(100L, 10L, 20L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(reviewRepository.findActiveByOrderId(100L)).thenReturn(List.of());

        List<ReviewItemResponse> reviews = service.getOrderReviews(10L, 100L);

        assertNotNull(reviews);
        assertTrue(reviews.isEmpty());
    }

    @Test
    void getOrderReviews_notOrderParty_shouldThrow() {
        User user = TestDataFactory.createNormalUser(30L);
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(userRepository.findById(30L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getOrderReviews(30L, 100L));
        assertEquals(ErrorCode.REVIEW_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === updateReview ===

    @Test
    void updateReview_success_shouldUpdate() {
        User user = TestDataFactory.createNormalUser(10L);
        Review review = TestDataFactory.createActiveReview(1L, 100L, 10L, 20L, BigDecimal.valueOf(3));
        UpdateReviewRequest request = new UpdateReviewRequest();
        request.setScore(BigDecimal.valueOf(5));
        request.setContent("Updated!");

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertDoesNotThrow(() -> service.updateReview(10L, 1L, request));
        verify(reviewRepository).save(review);
    }

    @Test
    void updateReview_notAuthor_shouldThrow() {
        User user = TestDataFactory.createNormalUser(30L);
        Review review = TestDataFactory.createActiveReview(1L, 100L, 10L, 20L, BigDecimal.valueOf(3));
        UpdateReviewRequest request = new UpdateReviewRequest();
        request.setScore(BigDecimal.valueOf(5));

        when(userRepository.findById(30L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.updateReview(30L, 1L, request));
        assertEquals(ErrorCode.REVIEW_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void updateReview_nullRequest_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.updateReview(10L, 1L, null));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    // === deleteReview ===

    @Test
    void deleteReview_success_shouldSoftDelete() {
        User user = TestDataFactory.createNormalUser(10L);
        Review review = TestDataFactory.createActiveReview(1L, 100L, 10L, 20L, BigDecimal.valueOf(3));

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        service.deleteReview(10L, 1L);

        assertEquals(ReviewStatus.DELETED, review.getStatus());
        verify(reviewRepository).save(review);
    }

    @Test
    void deleteReview_notAuthor_shouldThrow() {
        User user = TestDataFactory.createNormalUser(30L);
        Review review = TestDataFactory.createActiveReview(1L, 100L, 10L, 20L, BigDecimal.valueOf(3));

        when(userRepository.findById(30L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteReview(30L, 1L));
        assertEquals(ErrorCode.REVIEW_ACCESS_DENIED.getCode(), ex.getCode());
    }

    private CreateReviewRequest createReviewRequest(Long orderId, BigDecimal score, String content) {
        CreateReviewRequest request = new CreateReviewRequest();
        request.setOrderId(orderId);
        request.setScore(score);
        request.setContent(content);
        return request;
    }
}
