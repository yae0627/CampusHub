package com.campushub.campusbackend.integration;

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
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 纠纷全链路集成测试：裁定 EXECUTE/REJECT、和解、撤回。
 */
@Tag("integration-test")
class DisputeIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DisputeApplicationServiceImpl disputeService;

    @Autowired
    private CreditApplicationService creditService;

    // === 纠纷裁定 EXECUTE（投票 + 信用影响） ===

    @Test
    @DisplayName("纠纷裁定EXECUTE：发起 → 投票 → 管理员裁定 → 投诉方加分、被投诉方扣分")
    void disputeAdjudicateExecute() {
        Long userAId = registerUser("202600031", "Password123!", "ClientDispute");
        Long userBId = registerUser("202600032", "Password456!", "ProviderDispute");
        Long userCId = registerUser("202600033", "Pass333!", "VoterC");
        Long userDId = registerUser("202600034", "Pass444!", "VoterD");
        Long userEId = registerUser("202600035", "Pass555!", "VoterE");
        Long adminId = registerUser("202600099", "Admin999!", "AdminUser");
        promoteToAdmin(adminId);

        CreditResponse creditABefore = creditService.getUserCredit(userAId);
        CreditResponse creditBBefore = creditService.getUserCredit(userBId);

        Long demandId = publishDemand(userAId, BigDecimal.valueOf(40));
        Long orderId = createOrder(userBId, demandId);

        // 发起纠纷
        CreateDisputeRequest disputeReq = new CreateDisputeRequest();
        disputeReq.setOrderId(orderId);
        disputeReq.setReason("协助方未按要求完成任务");
        CreateDisputeResponse disputeRes = disputeService.createDispute(userAId, disputeReq);
        Long disputeId = disputeRes.getDisputeId();
        assertEquals("OPEN", disputeRes.getStatus());
        assertEquals("IN_DISPUTE", orderService.getOrderDetail(userAId, orderId).getStatus());

        assertNotificationExists(userAId, MessageType.CONFLICT_NOTIFICATION, "纠纷已发起", disputeId);
        assertNotificationExists(userBId, MessageType.CONFLICT_NOTIFICATION, "您被卷入一起纠纷", disputeId);

        // 投票：C、D 支持，E 反对
        VoteDisputeRequest supportVote = new VoteDisputeRequest();
        supportVote.setType("SUPPORT");
        disputeService.voteDispute(userCId, disputeId, supportVote);
        disputeService.voteDispute(userDId, disputeId, supportVote);

        VoteDisputeRequest opposeVote = new VoteDisputeRequest();
        opposeVote.setType("OPPOSE");
        VoteDisputeResponse voteE = disputeService.voteDispute(userEId, disputeId, opposeVote);
        assertEquals(2, voteE.getSupportCount());
        assertEquals(1, voteE.getOpposeCount());

        DisputeDetailResponse detailBefore = disputeService.getDisputeDetail(userAId, disputeId);
        assertEquals(2, detailBefore.getSupportCount());
        assertEquals(1, detailBefore.getOpposeCount());

        // 管理员裁定 EXECUTE
        AdjudicateDisputeRequest adjReq = new AdjudicateDisputeRequest();
        adjReq.setDecision("EXECUTE");
        adjReq.setReason("经查证投诉属实");
        AdjudicateDisputeResponse adjRes = disputeService.adjudicateDispute(disputeId, adjReq, adminId);
        assertEquals("RESOLVED", adjRes.getStatus());
        assertEquals("EXECUTE", adjRes.getDecision());

        assertNotificationExists(userAId, MessageType.CONFLICT_NOTIFICATION, "纠纷裁定结果", disputeId);
        assertNotificationExists(userBId, MessageType.CONFLICT_NOTIFICATION, "纠纷裁定结果", disputeId);

        // 信用分：投诉方加分，被投诉方扣分
        CreditResponse creditAAfter = creditService.getUserCredit(userAId);
        CreditResponse creditBAfter = creditService.getUserCredit(userBId);
        assertTrue(creditAAfter.getCreditScore().doubleValue() > creditABefore.getCreditScore().doubleValue(),
            "投诉方信用分应增加");
        assertTrue(creditBAfter.getCreditScore().doubleValue() < creditBBefore.getCreditScore().doubleValue(),
            "被投诉方信用分应减少");
    }

    // === 纠纷裁定 REJECT ===

    @Test
    @DisplayName("纠纷裁定REJECT：管理员驳回纠纷 → 收到通知")
    void disputeAdjudicateReject() {
        Long userAId = registerUser("202600101", "Password123!", "RejectA");
        Long userBId = registerUser("202600102", "Password456!", "RejectB");
        Long adminId = registerUser("202600199", "Admin999!", "RejectAdmin");
        promoteToAdmin(adminId);

        Long demandId = publishDemand(userAId, BigDecimal.valueOf(40));
        Long orderId = createOrder(userBId, demandId);

        CreateDisputeRequest disputeReq = new CreateDisputeRequest();
        disputeReq.setOrderId(orderId);
        disputeReq.setReason("测试驳回");
        CreateDisputeResponse disputeRes = disputeService.createDispute(userAId, disputeReq);
        Long disputeId = disputeRes.getDisputeId();

        AdjudicateDisputeRequest adjReq = new AdjudicateDisputeRequest();
        adjReq.setDecision("REJECT");
        adjReq.setReason("投诉理由不成立，予以驳回");
        AdjudicateDisputeResponse adjRes = disputeService.adjudicateDispute(disputeId, adjReq, adminId);
        assertEquals("REJECTED", adjRes.getStatus());
        assertEquals("REJECT", adjRes.getDecision());

        assertNotificationExists(userAId, MessageType.CONFLICT_NOTIFICATION, "纠纷裁定结果", disputeId);
        assertNotificationExists(userBId, MessageType.CONFLICT_NOTIFICATION, "纠纷裁定结果", disputeId);
    }

    // === 纠纷和解 ===

    @Test
    @DisplayName("纠纷和解：发起纠纷 → 和解 → RESOLVED，无信用影响")
    void disputeReconcile() {
        Long userAId = registerUser("202600081", "Password123!", "ReconcileA");
        Long userBId = registerUser("202600082", "Password456!", "ReconcileB");
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(40));
        Long orderId = createOrder(userBId, demandId);

        CreditResponse creditABefore = creditService.getUserCredit(userAId);
        CreditResponse creditBBefore = creditService.getUserCredit(userBId);

        CreateDisputeRequest disputeReq = new CreateDisputeRequest();
        disputeReq.setOrderId(orderId);
        disputeReq.setReason("沟通有误，申请调解");
        CreateDisputeResponse disputeRes = disputeService.createDispute(userAId, disputeReq);
        assertEquals("OPEN", disputeRes.getStatus());
        Long disputeId = disputeRes.getDisputeId();

        AdjudicateDisputeResponse reconcileRes = disputeService.reconcileDispute(userAId, disputeId);
        assertEquals("RESOLVED", reconcileRes.getStatus());

        CreditResponse creditAAfter = creditService.getUserCredit(userAId);
        CreditResponse creditBAfter = creditService.getUserCredit(userBId);
        assertEquals(creditABefore.getCreditScore().doubleValue(),
            creditAAfter.getCreditScore().doubleValue(), 0.01);
        assertEquals(creditBBefore.getCreditScore().doubleValue(),
            creditBAfter.getCreditScore().doubleValue(), 0.01);
    }

    // === 纠纷撤回 ===

    @Test
    @DisplayName("纠纷撤回：发起纠纷 → 撤回 → REJECTED，无信用影响")
    void disputeWithdraw() {
        Long userAId = registerUser("202600091", "Password123!", "WithdrawA");
        Long userBId = registerUser("202600092", "Password456!", "WithdrawB");
        Long demandId = publishDemand(userAId, BigDecimal.valueOf(30));
        Long orderId = createOrder(userBId, demandId);

        CreditResponse creditABefore = creditService.getUserCredit(userAId);

        CreateDisputeRequest disputeReq = new CreateDisputeRequest();
        disputeReq.setOrderId(orderId);
        disputeReq.setReason("搞错了，撤回");
        Long disputeId = disputeService.createDispute(userAId, disputeReq).getDisputeId();

        AdjudicateDisputeResponse withdrawRes = disputeService.withdrawDispute(userAId, disputeId);
        assertEquals("REJECTED", withdrawRes.getStatus());

        CreditResponse creditAAfter = creditService.getUserCredit(userAId);
        assertEquals(creditABefore.getCreditScore().doubleValue(),
            creditAAfter.getCreditScore().doubleValue(), 0.01);
    }
}
