package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.application.comment.impl.CommentApplicationServiceImpl;
import com.campushub.campusbackend.application.communication.dto.request.SendMessageRequest;
import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.communication.impl.ConversationApplicationServiceImpl;
import com.campushub.campusbackend.application.communication.impl.MessageApplicationServiceImpl;
import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateDemandResponse;
import com.campushub.campusbackend.application.content.dto.response.CreateInformationResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoriteResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationDetailResponse;
import com.campushub.campusbackend.application.content.dto.response.LikeResponse;
import com.campushub.campusbackend.application.content.impl.ContentApplicationServiceImpl;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.service.CreditApplicationService;
import com.campushub.campusbackend.application.dispute.dto.request.AdjudicateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.VoteDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.response.AdjudicateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.CreateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputeDetailResponse;
import com.campushub.campusbackend.application.dispute.dto.response.VoteDisputeResponse;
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
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;
import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;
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

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private CreditApplicationService creditService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommentApplicationServiceImpl commentService;

    @Autowired
    private MessageApplicationServiceImpl messageService;

    @Autowired
    private ConversationApplicationServiceImpl conversationService;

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

        // 通知校验：接单方收到"接单成功"，需求方收到"订单创建成功"
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "接单成功", orderId);
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单创建成功", orderId);

        // === 7. 用户 B 确认完成 ===
        assertDoesNotThrow(() -> orderService.completeOrder(userBId, orderId));

        // 仅一方确认，订单仍为 IN_PROGRESS
        OrderDetailResponse detailAfterB = orderService.getOrderDetail(userAId, orderId);
        assertEquals("IN_PROGRESS", detailAfterB.getStatus());

        // 通知校验：用户 A 收到"对方已确认完成"
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "对方已确认完成", orderId);

        // === 8. 用户 A 确认完成 → 进入 PENDING_REVIEW ===
        assertDoesNotThrow(() -> orderService.completeOrder(userAId, orderId));

        OrderDetailResponse detailAfterBoth = orderService.getOrderDetail(userAId, orderId);
        assertEquals("PENDING_REVIEW", detailAfterBoth.getStatus());

        // 通知校验：双方收到"订单待评价"
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单待评价", orderId);
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "订单待评价", orderId);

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

        // 通知校验：用户 B 收到"收到新评价"
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "收到新评价", orderId);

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

        // 通知校验：双方收到"订单已完成" + 信用分变动通知
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单已完成", orderId);
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "订单已完成", orderId);
        assertNotificationExists(userAId, MessageType.CREDIT_NOTIFICATION, "信用分变动", orderId);
        assertNotificationExists(userBId, MessageType.CREDIT_NOTIFICATION, "信用分变动", orderId);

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

        // 通知校验：订单创建通知
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "接单成功", orderId);
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单创建成功", orderId);

        // 用户 B 发起取消
        assertDoesNotThrow(() -> orderService.cancelOrder(userBId, orderId));
        OrderDetailResponse detailAfterB = orderService.getOrderDetail(userAId, orderId);
        assertEquals("IN_PROGRESS", detailAfterB.getStatus(), "仅一方取消，状态仍为 IN_PROGRESS");

        // 通知校验：用户 A 收到"对方申请取消订单"
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "对方申请取消订单", orderId);

        // 用户 A 确认取消 → 订单变为 CANCELED
        assertDoesNotThrow(() -> orderService.cancelOrder(userAId, orderId));
        OrderDetailResponse detailAfterBoth = orderService.getOrderDetail(userAId, orderId);
        assertEquals("CANCELED", detailAfterBoth.getStatus());

        // 通知校验：双方收到"订单已取消"
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单已取消", orderId);
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "订单已取消", orderId);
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
        Long approvalOrderId = orderDetail.getOrderId();

        // 通知校验：审批接单后双方收到订单创建通知
        assertNotificationExists(userAId, MessageType.ORDER_NOTIFICATION, "订单创建成功", approvalOrderId);
        assertNotificationExists(userBId, MessageType.ORDER_NOTIFICATION, "接单成功", approvalOrderId);
    }

    // ==================== 纠纷流程 ====================

    @Test
    @DisplayName("纠纷流程：发起纠纷 → 多人投票 → 管理员裁定 → 信用分更新")
    void disputeFullChain() {
        // 注册用户 A（需求方，投诉人）
        Long userAId = registerUser("202600031", "Password123!", "ClientDispute");
        // 注册用户 B（协助方，被投诉人）
        Long userBId = registerUser("202600032", "Password456!", "ProviderDispute");
        // 注册投票用户 C、D、E
        Long userCId = registerUser("202600033", "Pass333!", "VoterC");
        Long userDId = registerUser("202600034", "Pass444!", "VoterD");
        Long userEId = registerUser("202600035", "Pass555!", "VoterE");
        // 注册管理员
        Long adminId = registerUser("202600099", "Admin999!", "AdminUser");
        promoteToAdmin(adminId);

        // 记录裁定前信用分
        CreditResponse creditABefore = creditService.getUserCredit(userAId);
        CreditResponse creditBBefore = creditService.getUserCredit(userBId);
        assertNotNull(creditABefore);
        assertNotNull(creditBBefore);

        // 用户 A 发布需求
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(40));

        // 用户 B 接单
        Long orderId = createOrder(userBId, demandId);

        // 用户 A 发起纠纷
        CreateDisputeRequest disputeReq = new CreateDisputeRequest();
        disputeReq.setOrderId(orderId);
        disputeReq.setReason("协助方未按要求完成任务，沟通无果");

        CreateDisputeResponse disputeRes = disputeService.createDispute(userAId, disputeReq);
        assertNotNull(disputeRes.getDisputeId());
        assertEquals(orderId, disputeRes.getOrderId());
        assertEquals("OPEN", disputeRes.getStatus());
        Long disputeId = disputeRes.getDisputeId();

        // 通知校验
        assertNotificationExists(userAId, MessageType.CONFLICT_NOTIFICATION, "纠纷已发起", disputeId);
        assertNotificationExists(userBId, MessageType.CONFLICT_NOTIFICATION, "您被卷入一起纠纷", disputeId);

        // 订单流转至 IN_DISPUTE
        assertEquals("IN_DISPUTE", orderService.getOrderDetail(userAId, orderId).getStatus());

        // === 公众投票 ===

        // C、D 支持投诉方
        VoteDisputeRequest supportVote = new VoteDisputeRequest();
        supportVote.setType("SUPPORT");
        VoteDisputeResponse voteC = disputeService.voteDispute(userCId, disputeId, supportVote);
        assertEquals(1, voteC.getSupportCount());
        assertEquals(0, voteC.getOpposeCount());

        VoteDisputeResponse voteD = disputeService.voteDispute(userDId, disputeId, supportVote);
        assertEquals(2, voteD.getSupportCount());
        assertEquals(0, voteD.getOpposeCount());

        // E 反对投诉方
        VoteDisputeRequest opposeVote = new VoteDisputeRequest();
        opposeVote.setType("OPPOSE");
        VoteDisputeResponse voteE = disputeService.voteDispute(userEId, disputeId, opposeVote);
        assertEquals(2, voteE.getSupportCount());
        assertEquals(1, voteE.getOpposeCount());

        // 验证纠纷详情中的票数
        DisputeDetailResponse detailBeforeAdjudicate = disputeService.getDisputeDetail(userAId, disputeId);
        assertEquals(2, detailBeforeAdjudicate.getSupportCount());
        assertEquals(1, detailBeforeAdjudicate.getOpposeCount());

        // === 管理员裁定 ===
        AdjudicateDisputeRequest adjudicateReq = new AdjudicateDisputeRequest();
        adjudicateReq.setDecision("EXECUTE");
        adjudicateReq.setReason("经查证投诉属实，裁定投诉成立");

        AdjudicateDisputeResponse adjudicateRes =
            disputeService.adjudicateDispute(disputeId, adjudicateReq, adminId);
        assertEquals("RESOLVED", adjudicateRes.getStatus());
        assertEquals("EXECUTE", adjudicateRes.getDecision());

        // 验证纠纷已关闭
        DisputeDetailResponse detailAfterAdjudicate = disputeService.getDisputeDetail(userAId, disputeId);
        assertEquals("RESOLVED", detailAfterAdjudicate.getStatus());
        assertEquals("EXECUTE", detailAfterAdjudicate.getDecision());

        // 通知校验：双方收到裁定通知
        assertNotificationExists(userAId, MessageType.CONFLICT_NOTIFICATION, "纠纷裁定结果", disputeId);
        assertNotificationExists(userBId, MessageType.CONFLICT_NOTIFICATION, "纠纷裁定结果", disputeId);

        // === 信用分校验 ===
        CreditResponse creditAAfter = creditService.getUserCredit(userAId);
        CreditResponse creditBAfter = creditService.getUserCredit(userBId);

        // 投诉人（赢方）：信用分应增加
        assertTrue(creditAAfter.getCreditScore().doubleValue() > creditABefore.getCreditScore().doubleValue(),
            String.format("投诉人信用分应增加: before=%.1f, after=%.1f",
                creditABefore.getCreditScore(), creditAAfter.getCreditScore()));

        // 被投诉人（输方）：信用分应减少
        assertTrue(creditBAfter.getCreditScore().doubleValue() < creditBBefore.getCreditScore().doubleValue(),
            String.format("被投诉人信用分应减少: before=%.1f, after=%.1f",
                creditBBefore.getCreditScore(), creditBAfter.getCreditScore()));

        // 信用分变动通知（relatedId 为 null，因为纠纷信用更新暂不关联具体 ID）
        assertNotificationExists(userAId, MessageType.CREDIT_NOTIFICATION, "信用分变动", null);
        assertNotificationExists(userBId, MessageType.CREDIT_NOTIFICATION, "信用分变动", null);
    }

    // ==================== 资讯流程 ====================

    @Test
    @DisplayName("资讯流程：发布 → 点赞 → 评论内容 → 回复评论 → 收藏 → 验证")
    void informationFullChain() {
        // 注册用户 A（资讯发布者）
        Long userAId = registerUser("202600041", "Password123!", "InfoAuthor");
        // 注册用户 B（资讯读者）
        Long userBId = registerUser("202600042", "Password456!", "InfoReader");

        // === 1. 用户 A 发布资讯 ===
        CreateInformationRequest infoReq = new CreateInformationRequest();
        infoReq.setTitle("校园文化节活动通知");
        infoReq.setDescription("本学期校园文化节将于下周五举行，届时将有社团展演、美食摊位等活动，欢迎全校师生参加。");
        infoReq.setTags(List.of("LEARNING_MATERIAL", "CAMPUS_NEWS"));

        CreateInformationResponse infoRes = contentService.publishInformation(userAId, infoReq);
        assertNotNull(infoRes);
        assertNotNull(infoRes.getContentId());
        assertEquals("校园文化节活动通知", infoRes.getTitle());
        assertEquals(userAId, infoRes.getAuthorId());
        Long infoId = infoRes.getContentId();

        // === 2. 用户 B 点赞资讯 ===
        LikeResponse likeRes = contentService.likeInformation(userBId, infoId);
        assertNotNull(likeRes);
        assertEquals(infoId, likeRes.getContentId());
        assertEquals(1L, likeRes.getLikeCount());

        // === 3. 用户 B 评论资讯（顶级评论，对内容本身评论） ===
        CreateCommentRequest commentOnContentReq = new CreateCommentRequest();
        commentOnContentReq.setTargetId(infoId);
        commentOnContentReq.setTargetType("CONTENT");
        commentOnContentReq.setText("活动很有意义，一定参加！");

        CreateCommentResponse commentOnContentRes = commentService.createComment(userBId, commentOnContentReq);
        assertNotNull(commentOnContentRes);
        assertNotNull(commentOnContentRes.getCommentId());
        assertEquals(infoId, commentOnContentRes.getTargetId());
        assertEquals("CONTENT", commentOnContentRes.getTargetType());
        assertEquals(userBId, commentOnContentRes.getAuthorId());
        Long topCommentId = commentOnContentRes.getCommentId();

        // === 4. 用户 A 回复用户 B 的评论（对评论进行评论） ===
        CreateCommentRequest replyReq = new CreateCommentRequest();
        replyReq.setTargetId(infoId);
        replyReq.setTargetType("CONTENT");
        replyReq.setParentCommentId(topCommentId);
        replyReq.setText("欢迎参加！记得提前在系统报名哦。");

        CreateCommentResponse replyRes = commentService.createComment(userAId, replyReq);
        assertNotNull(replyRes);
        assertNotNull(replyRes.getCommentId());
        assertEquals(userAId, replyRes.getAuthorId());

        // === 5. 用户 B 收藏资讯 ===
        FavoriteResponse favRes = contentService.addFavorite(userBId, infoId);
        assertNotNull(favRes);
        assertEquals(infoId, favRes.getContentId());
        assertNotNull(favRes.getFavoriteId());

        // === 6. 验证数据库中各计数正确（绕过 JPA 一级缓存） ===
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT like_count FROM contents WHERE content_id = ?", Long.class, infoId));
        // comment_count 仅统计顶级评论数量（回复不计入）
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT comment_count FROM contents WHERE content_id = ?", Long.class, infoId));
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT favorite_count FROM contents WHERE content_id = ?", Long.class, infoId));

        // 验证用户 B 视角的详情状态
        InformationDetailResponse detailB = contentService.getInformationDetail(infoId, userBId);
        assertNotNull(detailB);
        assertEquals(infoId, detailB.getContentId());
        assertEquals("校园文化节活动通知", detailB.getTitle());
        assertTrue(detailB.getLiked(), "用户 B 已点赞");
        assertTrue(detailB.getFavorited(), "用户 B 已收藏");

        // === 7. 验证用户 A 视角（未点赞 + 未收藏） ===
        InformationDetailResponse detailA = contentService.getInformationDetail(infoId, userAId);
        assertNotNull(detailA);
        assertFalse(detailA.getLiked(), "用户 A 未点赞");
        assertFalse(detailA.getFavorited(), "用户 A 未收藏");

        // === 8. 验证顶级评论列表 ===
        CommentPageResponse topComments = commentService.listComments(infoId, "CONTENT", 1, 10);
        assertNotNull(topComments);
        assertEquals(1, topComments.getItems().size());
        assertEquals(1, topComments.getTotal());
        assertEquals("活动很有意义，一定参加！", topComments.getItems().get(0).getText());
        assertEquals(1L, topComments.getItems().get(0).getReplyCount());

        // === 9. 验证评论回复列表 ===
        CommentPageResponse replies = commentService.listReplies(topCommentId, 1, 10);
        assertNotNull(replies);
        assertEquals(1, replies.getItems().size());
        assertEquals(1, replies.getTotal());
        assertEquals("欢迎参加！记得提前在系统报名哦。", replies.getItems().get(0).getText());
    }

    // ==================== 会话流程 ====================

    @Test
    @DisplayName("会话流程：双用户互发消息 → 删除消息 → 撤回消息 → 验证")
    void conversationFullChain() {
        // 注册用户 A
        Long userAId = registerUser("202600051", "Password123!", "ChatUserA");
        // 注册用户 B
        Long userBId = registerUser("202600052", "Password456!", "ChatUserB");

        // === 1. 用户 A 发送消息给 B ===
        SendMessageRequest msgReq1 = new SendMessageRequest();
        msgReq1.setParticipantId(userBId);
        msgReq1.setContent("你好，请问明天的活动是几点开始？");

        MessageResponse msgRes1 = messageService.sendMessage(userAId, msgReq1);
        assertNotNull(msgRes1);
        assertNotNull(msgRes1.getMessageId());
        assertNotNull(msgRes1.getConversationId());
        assertEquals(userAId, msgRes1.getSenderId());
        Long conversationId = msgRes1.getConversationId();
        Long msgId1 = msgRes1.getMessageId();

        // === 2. 用户 B 回复消息给 A ===
        SendMessageRequest msgReq2 = new SendMessageRequest();
        msgReq2.setParticipantId(userAId);
        msgReq2.setContent("下午3点，在图书馆一楼。");

        MessageResponse msgRes2 = messageService.sendMessage(userBId, msgReq2);
        assertNotNull(msgRes2);
        assertNotNull(msgRes2.getMessageId());
        assertEquals(conversationId, msgRes2.getConversationId(), "应使用同一个会话");
        assertEquals(userBId, msgRes2.getSenderId());
        Long msgId2 = msgRes2.getMessageId();

        // === 3. 验证会话列表（A 视角） ===
        List<ConversationResponse> convsA = conversationService.getConversations(userAId, null);
        assertNotNull(convsA);
        assertEquals(1, convsA.size());
        ConversationResponse convA = convsA.get(0);
        assertEquals(conversationId, convA.getConversationId());
        assertEquals(userBId, convA.getParticipantId());
        assertEquals("ChatUserB", convA.getParticipantName());

        // === 4. 验证会话列表（B 视角） ===
        List<ConversationResponse> convsB = conversationService.getConversations(userBId, null);
        assertEquals(1, convsB.size());
        assertEquals(userAId, convsB.get(0).getParticipantId());
        assertEquals("ChatUserA", convsB.get(0).getParticipantName());

        // === 5. 验证双方都能看到 2 条消息 ===
        MessagePageResponse msgsA = conversationService.getConversationMessages(conversationId, userAId, 1, 20);
        assertEquals(2, msgsA.getTotal());
        assertEquals(2, msgsA.getItems().size());

        MessagePageResponse msgsB = conversationService.getConversationMessages(conversationId, userBId, 1, 20);
        assertEquals(2, msgsB.getTotal());

        // === 6. 用户 B 删除 A 的第一条消息（接收者侧软删除） ===
        messageService.deleteMessage(msgId1, userBId);

        // B 视角：看不到 A 的消息了
        MessagePageResponse msgsBAfterDelete = conversationService.getConversationMessages(conversationId, userBId, 1, 20);
        assertEquals(1, msgsBAfterDelete.getTotal(), "B 应只能看到自己的消息");
        assertEquals(msgId2, msgsBAfterDelete.getItems().get(0).getMessageId());

        // A 视角：仍然能看到自己发的消息
        MessagePageResponse msgsAAfterDelete = conversationService.getConversationMessages(conversationId, userAId, 1, 20);
        assertEquals(2, msgsAAfterDelete.getTotal(), "A 应仍能看到 2 条消息");

        // === 7. 用户 B 撤回自己的消息 ===
        messageService.recallMessage(msgId2, userBId);

        // A 视角：B 的消息应标记为已撤回
        MessagePageResponse msgsAAfterRecall = conversationService.getConversationMessages(conversationId, userAId, 1, 20);
        assertEquals(2, msgsAAfterRecall.getTotal());
        boolean hasRecalled = msgsAAfterRecall.getItems().stream()
                .anyMatch(m -> m.getMessageId().equals(msgId2) && m.getIsRecalled());
        assertTrue(hasRecalled, "B 的消息应标记为已撤回");

        // B 视角：之前已删除 A 的消息，此时只能看到自己已撤回的消息
        MessagePageResponse msgsBAfterRecall = conversationService.getConversationMessages(conversationId, userBId, 1, 20);
        assertEquals(1, msgsBAfterRecall.getTotal());
        assertEquals(msgId2, msgsBAfterRecall.getItems().get(0).getMessageId());
        assertTrue(msgsBAfterRecall.getItems().get(0).getIsRecalled(), "B 自己的消息也是已撤回状态");
    }

    // ==================== 通知断言辅助方法 ====================

    /**
     * 断言指定用户收到了匹配标题和关联 ID 的通知。
     */
    private void assertNotificationExists(Long userId, MessageType type, String title, Long relatedId) {
        List<Notification> notifications = notificationRepository.findByRecipientId(userId, type, null, 1, 100);
        boolean found = notifications.stream()
            .anyMatch(n -> title.equals(n.getTitle())
                && (relatedId == null || relatedId.equals(n.getRelatedId())));
        assertTrue(found,
            String.format("应存在通知: userId=%d, type=%s, title=\"%s\", relatedId=%s",
                userId, type, title, relatedId));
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

    /** 将用户提升为管理员。 */
    private void promoteToAdmin(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在: " + userId));
        user.setIdentity(Identity.ADMIN);
        userRepository.save(user);
    }
}
