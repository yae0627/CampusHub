package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateDemandResponse;
import com.campushub.campusbackend.application.order.dto.request.ApplyOrderRequest;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.ApplyOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.CreateOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderDetailResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderRequestItemResponse;
import com.campushub.campusbackend.application.review.dto.request.CreateReviewRequest;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.dto.response.ReviewItemResponse;
import com.campushub.campusbackend.application.review.impl.ReviewApplicationServiceImpl;
import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 订单生命周期集成测试：正常完成、取消、审批接单、撤销操作。
 */
@Tag("integration-test")
class FullChainIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ReviewApplicationServiceImpl reviewService;

    // ==================== 正常流程 ====================

    @Test
    @DisplayName("正常流程：注册 → 登录 → 发布需求 → 接单 → 双方确认完成 → 互评")
    void fullChainHappyPath() {
        // 注册用户 A（需求方）
        Long userAId = registerUser("202600001", "Password123!", "ClientUser");
        // 注册用户 B（协助方）
        Long userBId = registerUser("202600002", "Password456!", "ProviderUser");

        // 用户 A 登录
        LoginRequest loginA = new LoginRequest();
        loginA.setStudentId("202600001");
        loginA.setPassword("Password123!");
        LoginResponse tokenA = authService.login(loginA);
        assertNotNull(tokenA.getToken());
        assertEquals(userAId, Long.parseLong(tokenA.getUserId()));

        // 用户 A 发布需求
        CreateDemandRequest demandReq = new CreateDemandRequest();
        demandReq.setTitle("帮忙搬运行李");
        demandReq.setDescription("需要帮忙从宿舍3号楼搬3个行李箱到校门口");
        demandReq.setLocation("宿舍3号楼");
        demandReq.setReward(BigDecimal.valueOf(50));
        demandReq.setDeadline(LocalDateTime.now().plusDays(7));
        demandReq.setIsNeedAgree(false);
        demandReq.setCampus("XIANLIN");

        CreateDemandResponse demandRes = contentService.publishDemand(userAId, demandReq);
        assertEquals("帮忙搬运行李", demandRes.getTitle());
        Long demandId = demandRes.getContentId();

        // 用户 B 直接接单
        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setDemandId(demandId);
        CreateOrderResponse orderRes = orderService.createOrder(userBId, orderReq);
        assertEquals("IN_PROGRESS", orderRes.getStatus());
        Long orderId = orderRes.getOrderId();

        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "接单成功", orderId);
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单创建成功", orderId);

        // B 确认完成（仅一方确认，状态不变）
        assertDoesNotThrow(() -> orderService.completeOrder(userBId, orderId));
        assertEquals("IN_PROGRESS", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "对方已确认完成", orderId);

        // A 确认完成 → PENDING_REVIEW
        assertDoesNotThrow(() -> orderService.completeOrder(userAId, orderId));
        assertEquals("PENDING_REVIEW", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单待评价", orderId);
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "订单待评价", orderId);

        // 双方互评 → COMPLETED
        CreateReviewRequest reviewAReq = new CreateReviewRequest();
        reviewAReq.setOrderId(orderId);
        reviewAReq.setScore(BigDecimal.valueOf(5));
        reviewAReq.setContent("非常靠谱，效率很高！");
        CreateReviewResponse reviewARes = reviewService.createReview(userAId, reviewAReq);
        assertEquals(orderId, reviewARes.getOrderId());
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "收到新评价", orderId);

        CreateReviewRequest reviewBReq = new CreateReviewRequest();
        reviewBReq.setOrderId(orderId);
        reviewBReq.setScore(BigDecimal.valueOf(4));
        reviewBReq.setContent("发布方沟通顺畅。");
        reviewService.createReview(userBId, reviewBReq);

        assertEquals("COMPLETED", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单已完成", orderId);
        assertNotificationExists(userBId, MessageType.CREDIT_NOTIFICATION, "信用分变动", orderId);

        // 验证双方评价可见
        List<ReviewItemResponse> reviews = reviewService.getOrderReviews(userAId, orderId);
        assertEquals(2, reviews.size());
    }

    // ==================== 取消订单 ====================

    @Test
    @DisplayName("取消订单：双方先后确认取消 → 订单取消")
    void cancelOrderFullChain() {
        Long userAId = registerUser("202600011", "Password123!", "ClientCancel");
        Long userBId = registerUser("202600012", "Password456!", "ProviderCancel");
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(30));
        Long orderId = createOrder(userBId, demandId);

        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "接单成功", orderId);
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单创建成功", orderId);

        // B 发起取消（仅一方）
        assertDoesNotThrow(() -> orderService.cancelOrder(userBId, orderId));
        assertEquals("IN_PROGRESS", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "对方申请取消订单", orderId);

        // A 确认取消 → CANCELED
        assertDoesNotThrow(() -> orderService.cancelOrder(userAId, orderId));
        assertEquals("CANCELED", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单已取消", orderId);
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "订单已取消", orderId);
    }

    // ==================== 审批接单 ====================

    @Test
    @DisplayName("审批接单：发布审批需求 → 申请 → 需求方批准 → 订单创建")
    void approvalOrderFullChain() {
        Long userAId = registerUser("202600021", "Password123!", "ClientApproval");
        Long userBId = registerUser("202600022", "Password456!", "ApplicantUser");

        CreateDemandRequest demandReq = new CreateDemandRequest();
        demandReq.setTitle("代取快递");
        demandReq.setDescription("帮忙从菜鸟驿站取快递");
        demandReq.setLocation("菜鸟驿站");
        demandReq.setReward(BigDecimal.valueOf(20));
        demandReq.setDeadline(LocalDateTime.now().plusDays(3));
        demandReq.setIsNeedAgree(true);
        demandReq.setCampus("XIANLIN");
        CreateDemandResponse demandRes = contentService.publishDemand(userAId, demandReq);
        Long demandId = demandRes.getContentId();

        // B 申请接单
        ApplyOrderRequest applyReq = new ApplyOrderRequest();
        applyReq.setDemandId(demandId);
        ApplyOrderResponse applyRes = orderService.applyOrder(userBId, applyReq);
        assertEquals("PENDING", applyRes.getStatus());
        Long requestId = applyRes.getRequestId();

        // 查看申请列表
        List<OrderRequestItemResponse> requests = orderService.listOrderRequestsByDemand(userAId, demandId);
        assertEquals(1, requests.size());
        assertEquals(requestId, requests.get(0).getRequestId());

        // A 批准 → 订单创建
        assertDoesNotThrow(() -> orderService.approveOrderRequest(userAId, requestId));
        OrderDetailResponse orderDetail = orderService.getOrderDetail(userAId,
            orderService.listMyOrders(userAId, "publisher", null, 1, 10)
                .getItems().get(0).getOrderId());
        assertEquals("IN_PROGRESS", orderDetail.getStatus());
    }

    // ==================== 撤销操作 ====================

    @Test
    @DisplayName("撤销完成确认：单方确认后撤销 → PENDING_REVIEW后不可撤销")
    void revokeCompleteFlow() {
        Long userAId = registerUser("202600061", "Password123!", "RevokeCompA");
        Long userBId = registerUser("202600062", "Password456!", "RevokeCompB");
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(40));
        Long orderId = createOrder(userBId, demandId);

        // A 确认完成 → 撤销
        orderService.completeOrder(userAId, orderId);
        orderService.revokeComplete(userAId, orderId);
        assertEquals("IN_PROGRESS", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "对方撤销了完成确认", orderId);

        // 双方确认完成 → PENDING_REVIEW
        orderService.completeOrder(userAId, orderId);
        orderService.completeOrder(userBId, orderId);
        assertEquals("PENDING_REVIEW", orderService.getOrderDetail(userAId, orderId).getStatus());

        // PENDING_REVIEW 后不可撤销
        BusinessException ex = assertThrows(BusinessException.class,
            () -> orderService.revokeComplete(userAId, orderId));
        assertEquals(ErrorCode.ORDER_STATUS_CONFLICT.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("撤销取消申请：单方申请取消后撤销 → CANCELED后不可撤销")
    void revokeCancelFlow() {
        Long userAId = registerUser("202600071", "Password123!", "RevokeCancA");
        Long userBId = registerUser("202600072", "Password456!", "RevokeCancB");
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(30));
        Long orderId = createOrder(userBId, demandId);

        // B 申请取消 → 撤销
        orderService.cancelOrder(userBId, orderId);
        orderService.revokeCancel(userBId, orderId);
        assertEquals("IN_PROGRESS", orderService.getOrderDetail(userAId, orderId).getStatus());
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "对方撤销了取消申请", orderId);

        // 双方确认取消 → CANCELED
        orderService.cancelOrder(userBId, orderId);
        orderService.cancelOrder(userAId, orderId);
        assertEquals("CANCELED", orderService.getOrderDetail(userAId, orderId).getStatus());

        // CANCELED 后不可撤销
        BusinessException ex = assertThrows(BusinessException.class,
            () -> orderService.revokeCancel(userBId, orderId));
        assertEquals(ErrorCode.ORDER_STATUS_CONFLICT.getCode(), ex.getCode());
    }
}
