package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateDemandResponse;
import com.campushub.campusbackend.application.content.impl.ContentApplicationServiceImpl;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.response.CreateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputeDetailResponse;
import com.campushub.campusbackend.application.dispute.impl.DisputeApplicationServiceImpl;
import com.campushub.campusbackend.application.order.dto.request.ApplyOrderRequest;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.ApplyOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.CreateOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderDetailResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderRequestItemResponse;
import com.campushub.campusbackend.application.order.impl.OrderApplicationServiceImpl;
import com.campushub.campusbackend.application.review.dto.request.CreateReviewRequest;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.dto.response.ReviewItemResponse;
import com.campushub.campusbackend.application.review.impl.ReviewApplicationServiceImpl;
import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.impl.AuthApplicationServiceImpl;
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
 * 全链路集成测试：用户注册 → 登录 → 发布需求 → 接单 → 完成 → 互评。
 * <p>
 * 使用本机 MySQL（campushub_test 库），覆盖 CampusHub 核心业务流程。
 * 需要本机 MySQL 服务运行中。
 */
@Tag("integration-test")
class FullChainIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AuthApplicationServiceImpl authService;

    @Autowired
    private ContentApplicationServiceImpl contentService;

    @Autowired
    private OrderApplicationServiceImpl orderService;

    @Autowired
    private ReviewApplicationServiceImpl reviewService;

    @Autowired
    private DisputeApplicationServiceImpl disputeService;

    // ==================== 正常流程 ====================

    @Test
    @DisplayName("正常流程：注册 → 登录 → 发布需求 → 接单 → 双方确认完成 → 互评")
    void fullChainHappyPath() {
        // === 1. 注册用户 A（需求方） ===
        RegisterRequest reqA = new RegisterRequest();
        reqA.setStudentId("202600001");
        reqA.setPassword("Password123!");
        reqA.setConfirmPassword("Password123!");
        reqA.setNickname("ClientUser");
        reqA.setCampus("XIANLIN");

        RegisterResponse resA = authService.register(reqA);
        assertNotNull(resA);
        assertNotNull(resA.getUserId());
        Long userAId = Long.parseLong(resA.getUserId());
        assertEquals("202600001", resA.getStudentId());
        assertEquals("ClientUser", resA.getNickname());

        // === 2. 注册用户 B（协助方） ===
        RegisterRequest reqB = new RegisterRequest();
        reqB.setStudentId("202600002");
        reqB.setPassword("Password456!");
        reqB.setConfirmPassword("Password456!");
        reqB.setNickname("ProviderUser");
        reqB.setCampus("XIANLIN");

        RegisterResponse resB = authService.register(reqB);
        assertNotNull(resB);
        assertNotNull(resB.getUserId());
        Long userBId = Long.parseLong(resB.getUserId());
        assertEquals("202600002", resB.getStudentId());
        assertNotEquals(userAId, userBId);

        // === 3. 用户 A 登录 ===
        LoginRequest loginA = new LoginRequest();
        loginA.setStudentId("202600001");
        loginA.setPassword("Password123!");

        LoginResponse tokenA = authService.login(loginA);
        assertNotNull(tokenA);
        assertNotNull(tokenA.getToken());
        assertEquals(userAId, Long.parseLong(tokenA.getUserId()));

        // === 4. 用户 A 发布需求（无需审批，可直接接单） ===
        CreateDemandRequest demandReq = new CreateDemandRequest();
        demandReq.setTitle("帮忙搬运行李");
        demandReq.setDescription("需要帮忙从宿舍3号楼搬3个行李箱到校门口");
        demandReq.setLocation("宿舍3号楼");
        demandReq.setReward(BigDecimal.valueOf(50));
        demandReq.setDeadline(LocalDateTime.now().plusDays(7));
        demandReq.setIsNeedAgree(false);
        demandReq.setCampus("XIANLIN");

        CreateDemandResponse demandRes = contentService.publishDemand(userAId, demandReq);
        assertNotNull(demandRes);
        assertNotNull(demandRes.getContentId());
        assertEquals("帮忙搬运行李", demandRes.getTitle());
        Long demandId = demandRes.getContentId();

        // === 5. 用户 B 登录 ===
        LoginRequest loginB = new LoginRequest();
        loginB.setStudentId("202600002");
        loginB.setPassword("Password456!");

        LoginResponse tokenB = authService.login(loginB);
        assertNotNull(tokenB);
        assertNotNull(tokenB.getToken());
        assertEquals(userBId, Long.parseLong(tokenB.getUserId()));

        // === 6. 用户 B 直接接单 ===
        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setDemandId(demandId);

        CreateOrderResponse orderRes = orderService.createOrder(userBId, orderReq);
        assertNotNull(orderRes);
        assertNotNull(orderRes.getOrderId());
        assertEquals(demandId, orderRes.getDemandId());
        assertEquals("IN_PROGRESS", orderRes.getStatus());
        Long orderId = orderRes.getOrderId();

        // === 7. 用户 B 确认完成 ===
        assertDoesNotThrow(() -> orderService.completeOrder(userBId, orderId));

        // 仅一方确认，订单仍为 IN_PROGRESS
        OrderDetailResponse detailAfterB = orderService.getOrderDetail(userAId, orderId);
        assertEquals("IN_PROGRESS", detailAfterB.getStatus());

        // === 8. 用户 A 确认完成 → 进入 PENDING_REVIEW ===
        assertDoesNotThrow(() -> orderService.completeOrder(userAId, orderId));

        OrderDetailResponse detailAfterBoth = orderService.getOrderDetail(userAId, orderId);
        assertEquals("PENDING_REVIEW", detailAfterBoth.getStatus());

        // === 9. 用户 A 评价用户 B ===
        CreateReviewRequest reviewAReq = new CreateReviewRequest();
        reviewAReq.setOrderId(orderId);
        reviewAReq.setScore(BigDecimal.valueOf(5));
        reviewAReq.setContent("非常靠谱，效率很高！");

        CreateReviewResponse reviewARes = reviewService.createReview(userAId, reviewAReq);
        assertNotNull(reviewARes);
        assertNotNull(reviewARes.getReviewId());
        assertEquals(orderId, reviewARes.getOrderId());
        assertEquals(0, BigDecimal.valueOf(5).compareTo(reviewARes.getScore()));

        // === 10. 用户 B 评价用户 A → 订单进入 COMPLETED ===
        CreateReviewRequest reviewBReq = new CreateReviewRequest();
        reviewBReq.setOrderId(orderId);
        reviewBReq.setScore(BigDecimal.valueOf(4));
        reviewBReq.setContent("发布方沟通顺畅，需求描述清晰。");

        CreateReviewResponse reviewBRes = reviewService.createReview(userBId, reviewBReq);
        assertNotNull(reviewBRes);
        assertNotNull(reviewBRes.getReviewId());

        // 双方评价完毕，订单状态变为 COMPLETED
        OrderDetailResponse detailAfterReviews = orderService.getOrderDetail(userAId, orderId);
        assertEquals("COMPLETED", detailAfterReviews.getStatus());

        // === 11. 验证双方评价可见 ===
        List<ReviewItemResponse> reviews = reviewService.getOrderReviews(userAId, orderId);
        assertEquals(2, reviews.size());

        boolean hasRating5 = reviews.stream()
                .anyMatch(r -> r.getScore() != null
                        && r.getScore().compareTo(BigDecimal.valueOf(5)) == 0);
        boolean hasRating4 = reviews.stream()
                .anyMatch(r -> r.getScore() != null
                        && r.getScore().compareTo(BigDecimal.valueOf(4)) == 0);
        assertTrue(hasRating5, "应包含用户 A 的 5 星评价");
        assertTrue(hasRating4, "应包含用户 B 的 4 星评价");
    }

    // ==================== 取消订单流程 ====================

    @Test
    @DisplayName("取消订单：双方先后确认取消 → 订单取消 → 需求恢复")
    void cancelOrderFullChain() {
        // 注册用户 A（需求方）
        Long userAId = registerUser("202600011", "Password123!", "ClientCancel");
        // 注册用户 B（协助方）
        Long userBId = registerUser("202600012", "Password456!", "ProviderCancel");

        // 用户 A 发布需求
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(30));

        // 用户 B 接单
        Long orderId = createOrder(userBId, demandId);

        // 用户 B 发起取消
        assertDoesNotThrow(() -> orderService.cancelOrder(userBId, orderId));
        OrderDetailResponse detailAfterB = orderService.getOrderDetail(userAId, orderId);
        assertEquals("IN_PROGRESS", detailAfterB.getStatus(), "仅一方取消，状态仍为 IN_PROGRESS");

        // 用户 A 确认取消 → 订单变为 CANCELED
        assertDoesNotThrow(() -> orderService.cancelOrder(userAId, orderId));
        OrderDetailResponse detailAfterBoth = orderService.getOrderDetail(userAId, orderId);
        assertEquals("CANCELED", detailAfterBoth.getStatus());
    }

    // ==================== 审批接单流程 ====================

    @Test
    @DisplayName("审批接单：发布审批需求 → 申请 → 需求方批准 → 订单创建")
    void approvalOrderFullChain() {
        // 注册用户 A（需求方）
        Long userAId = registerUser("202600021", "Password123!", "ClientApproval");
        // 注册用户 B（申请方）
        Long userBId = registerUser("202600022", "Password456!", "ApplicantUser");

        // 用户 A 发布需要审批的需求
        CreateDemandRequest demandReq = new CreateDemandRequest();
        demandReq.setTitle("代取快递");
        demandReq.setDescription("帮忙从菜鸟驿站取快递");
        demandReq.setLocation("菜鸟驿站");
        demandReq.setReward(BigDecimal.valueOf(20));
        demandReq.setDeadline(LocalDateTime.now().plusDays(3));
        demandReq.setIsNeedAgree(true);
        demandReq.setCampus("XIANLIN");

        CreateDemandResponse demandRes = contentService.publishDemand(userAId, demandReq);
        assertNotNull(demandRes.getContentId());
        Long demandId = demandRes.getContentId();

        // 用户 B 申请接单
        ApplyOrderRequest applyReq = new ApplyOrderRequest();
        applyReq.setDemandId(demandId);

        ApplyOrderResponse applyRes = orderService.applyOrder(userBId, applyReq);
        assertNotNull(applyRes.getRequestId());
        assertEquals("PENDING", applyRes.getStatus());
        Long requestId = applyRes.getRequestId();

        // 用户 A 查看接单请求列表
        List<OrderRequestItemResponse> requests =
                orderService.listOrderRequestsByDemand(userAId, demandId);
        assertEquals(1, requests.size());
        assertEquals(requestId, requests.get(0).getRequestId());

        // 用户 A 批准申请 → 订单创建
        assertDoesNotThrow(() -> orderService.approveOrderRequest(userAId, requestId));

        // 验证订单已创建，需求状态变为 IN_PROGRESS
        OrderDetailResponse orderDetail = orderService.getOrderDetail(userAId,
                orderService.listMyOrders(userAId, "publisher", null, 1, 10)
                        .getItems().get(0).getOrderId());
        assertEquals("IN_PROGRESS", orderDetail.getStatus());
    }

    // ==================== 纠纷流程 ====================

    @Test
    @DisplayName("纠纷流程：接单后发起纠纷 → 验证纠纷创建")
    void disputeFullChain() {
        // 注册用户 A（需求方）
        Long userAId = registerUser("202600031", "Password123!", "ClientDispute");
        // 注册用户 B（协助方）
        Long userBId = registerUser("202600032", "Password456!", "ProviderDispute");

        // 用户 A 发布需求
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(40));

        // 用户 B 接单
        Long orderId = createOrder(userBId, demandId);

        // 用户 A 发起纠纷
        CreateDisputeRequest disputeReq = new CreateDisputeRequest();
        disputeReq.setOrderId(orderId);
        disputeReq.setReason("协助方未按要求完成任务，沟通无果");

        CreateDisputeResponse disputeRes = disputeService.createDispute(userAId, disputeReq);
        assertNotNull(disputeRes);
        assertNotNull(disputeRes.getDisputeId());
        assertEquals(orderId, disputeRes.getOrderId());
        assertEquals("OPEN", disputeRes.getStatus());

        // 订单状态应流转至 IN_DISPUTE
        OrderDetailResponse orderAfterDispute = orderService.getOrderDetail(userAId, orderId);
        assertEquals("IN_DISPUTE", orderAfterDispute.getStatus());

        // 验证纠纷详情
        DisputeDetailResponse detail = disputeService.getDisputeDetail(userAId,
                disputeRes.getDisputeId());
        assertEquals(userAId, detail.getComplainantId());
        assertEquals(userBId, detail.getRespondentId());
        assertEquals("协助方未按要求完成任务，沟通无果", detail.getReason());

        // 用户 B（被投诉方）也可以查看纠纷
        DisputeDetailResponse detailForB = disputeService.getDisputeDetail(userBId,
                disputeRes.getDisputeId());
        assertNotNull(detailForB);
    }

    // ==================== 辅助方法 ====================

    private Long registerUser(String studentId, String password, String nickname) {
        RegisterRequest req = new RegisterRequest();
        req.setStudentId(studentId);
        req.setPassword(password);
        req.setConfirmPassword(password);
        req.setNickname(nickname);
        req.setCampus("XIANLIN");
        RegisterResponse res = authService.register(req);
        assertNotNull(res.getUserId());
        return Long.parseLong(res.getUserId());
    }

    private Long publishDemand(Long userId, BigDecimal reward) {
        CreateDemandRequest req = new CreateDemandRequest();
        req.setTitle("测试需求");
        req.setDescription("集成测试需求描述");
        req.setLocation("测试地点");
        req.setReward(reward);
        req.setDeadline(LocalDateTime.now().plusDays(7));
        req.setIsNeedAgree(false);
        req.setCampus("XIANLIN");
        CreateDemandResponse res = contentService.publishDemand(userId, req);
        assertNotNull(res.getContentId());
        return res.getContentId();
    }

    private Long createOrder(Long userId, Long demandId) {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setDemandId(demandId);
        CreateOrderResponse res = orderService.createOrder(userId, req);
        assertNotNull(res.getOrderId());
        assertEquals(demandId, res.getDemandId());
        assertEquals("IN_PROGRESS", res.getStatus());
        return res.getOrderId();
    }
}
