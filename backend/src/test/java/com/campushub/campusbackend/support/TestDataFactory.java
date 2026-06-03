package com.campushub.campusbackend.support;

import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.dispute.model.Dispute;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.model.OrderRequest;
import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 测试数据工厂，提供静态方法创建测试用的领域对象。
 * <p>
 * 所有方法返回的领域对象使用与真实领域模型一致的字段名和类型，
 * 可直接用于 Mockito 测试或集成测试。
 */
public class TestDataFactory {

    // ==================== User ====================

    public static User createNormalUser(Long userId) {
        User user = new User();
        user.setUserId(userId);
        user.setStudentId("202699" + String.format("%03d", userId % 1000));
        user.setPasswordHash("hashed_password");
        user.setNickname("TestUser" + userId);
        user.setCampus(Campus.XIANLIN);
        user.setEmail("user" + userId + "@example.com");
        user.setAvatarUrl("https://example.com/avatar/" + userId);
        user.setRegistrationDate(LocalDateTime.now());
        user.setUpdatedDate(LocalDateTime.now());
        user.setIdentity(Identity.NORMAL);
        user.setStatus(UserStatus.NORMAL);
        return user;
    }

    public static User createAdminUser(Long userId) {
        User user = createNormalUser(userId);
        user.setIdentity(Identity.ADMIN);
        return user;
    }

    public static User createBannedUser(Long userId) {
        User user = createNormalUser(userId);
        user.setStatus(UserStatus.BANNED);
        return user;
    }

    // ==================== Credit ====================

    public static Credit createCredit(Long userId, Double creditScore) {
        Credit credit = new Credit();
        credit.setUserId(userId);
        credit.setCreditScore(creditScore);
        credit.setLevel(evaluateCreditLevel(creditScore));
        credit.setViolationCount(0);
        credit.setUpdatedDate(LocalDateTime.now());
        return credit;
    }

    private static CreditLevel evaluateCreditLevel(Double creditScore) {
        if (creditScore >= 90) {
            return CreditLevel.HIGH;
        } else if (creditScore >= 75) {
            return CreditLevel.MEDIUM;
        } else {
            return CreditLevel.LOW;
        }
    }

    // ==================== DemandContent ====================

    public static DemandContent createOpenDemand(Long contentId, Long authorId, BigDecimal reward) {
        DemandContent demand = new DemandContent();
        demand.setContentId(contentId);
        demand.setAuthorId(authorId);
        demand.setTitle("Test Demand " + contentId);
        demand.setDescription("Description for demand " + contentId);
        demand.setLocation("Location " + contentId);
        demand.setReward(reward);
        demand.setDeadline(LocalDateTime.now().plusDays(7));
        demand.setIsNeedAgree(false);
        demand.setCampus(Campus.XIANLIN);
        demand.setDemandStatus(DemandStatus.OPEN);
        return demand;
    }

    // ==================== Order ====================

    public static Order createInProgressOrder(Long orderId, Long clientId, Long providerId) {
        Order order = Order.createOrder(orderId * 10, clientId, BigDecimal.valueOf(50));
        order.setOrderId(orderId);
        order.acceptOrder(providerId);
        return order;
    }

    public static Order createPendingReviewOrder(Long orderId, Long clientId, Long providerId) {
        Order order = createInProgressOrder(orderId, clientId, providerId);
        order.confirmComplete(clientId);
        order.confirmComplete(providerId);
        return order;
    }

    public static Order createCompletedOrder(Long orderId, Long clientId, Long providerId) {
        Order order = createPendingReviewOrder(orderId, clientId, providerId);
        order.confirmReview(clientId);
        order.confirmReview(providerId);
        return order;
    }

    // ==================== OrderRequest ====================

    public static OrderRequest createPendingRequest(Long requestId, Long demandId,
                                                     Long clientId, Long providerId) {
        OrderRequest req = OrderRequest.createRequest(demandId, clientId, providerId, "");
        req.setRequestId(requestId);
        return req;
    }

    // ==================== Review ====================

    public static Review createActiveReview(Long reviewId, Long orderId,
                                            Long fromUserId, Long toUserId,
                                            BigDecimal rating) {
        Review review = new Review(orderId, fromUserId, toUserId, rating, "Good work");
        review.setReviewId(reviewId);
        return review;
    }

    // ==================== Dispute ====================

    public static Dispute createOpenDispute(Long disputeId, Long orderId,
                                            Long complainantId, Long respondentId) {
        Dispute dispute = new Dispute(orderId, complainantId, respondentId,
                "Issue with order", List.of());
        dispute.setDisputeId(disputeId);
        return dispute;
    }
}
