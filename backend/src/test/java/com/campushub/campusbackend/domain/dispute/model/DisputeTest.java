package com.campushub.campusbackend.domain.dispute.model;

import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.DisputeStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 纠纷领域模型单元测试。
 * <p>
 * 测试对象：{@link Dispute}，封装投诉/纠纷的核心业务逻辑，包括纠纷创建、状态转移、
 * 处理结论等操作。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>纠纷创建：验证初始状态、提交人、纠纷类型等字段正确初始化</li>
 *   <li>状态转移：从PENDING→PROCESSING→RESOLVED/REJECTED的正常流程</li>
 *   <li>边界条件：状态转移非法（如重复resolve）、处理结论为空等</li>
 *   <li>业务规则：提交人与当事人不重复、处理时间记录、结论字段验证</li>
 * </ul>
 */
class DisputeTest {

    @Test
    void constructor_shouldInitializeAsOpen() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "Issue description", List.of(1L));

        assertEquals(100L, dispute.getOrderId());
        assertEquals(10L, dispute.getComplainantId());
        assertEquals(20L, dispute.getRespondentId());
        assertEquals("Issue description", dispute.getReason());
        assertEquals(List.of(1L), dispute.getImages());
        assertEquals(DisputeStatus.OPEN, dispute.getStatus());
        assertEquals(0, dispute.getSupportingCount());
        assertEquals(0, dispute.getOpposingCount());
        assertNotNull(dispute.getCreatedDate());
    }

    @Test
    void supportDispute_shouldIncrementCount() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.supportDispute();
        assertEquals(1, dispute.getSupportingCount());

        dispute.supportDispute();
        assertEquals(2, dispute.getSupportingCount());
    }

    @Test
    void opposeDispute_shouldIncrementCount() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.opposeDispute();
        assertEquals(1, dispute.getOpposingCount());
    }

    @Test
    void revokeSupport_shouldDecrementCount() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.supportDispute();
        dispute.supportDispute();

        dispute.revokeSupport();
        assertEquals(1, dispute.getSupportingCount());
    }

    @Test
    void revokeSupport_atZero_shouldNotGoBelowZero() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.revokeSupport();
        assertEquals(0, dispute.getSupportingCount());
    }

    @Test
    void revokeOppose_shouldDecrementCount() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.opposeDispute();

        dispute.revokeOppose();
        assertEquals(0, dispute.getOpposingCount());
    }

    @Test
    void revokeOppose_atZero_shouldNotGoBelowZero() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.revokeOppose();
        assertEquals(0, dispute.getOpposingCount());
    }

    @Test
    void adjudicate_execute_shouldTransitionToResolved() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.adjudicate(AdjudicateDecision.EXECUTE, "Resolved reason");

        assertEquals(DisputeStatus.RESOLVED, dispute.getStatus());
        assertEquals(AdjudicateDecision.EXECUTE, dispute.getDecision());
        assertEquals("Resolved reason", dispute.getAdjudicateReason());
        assertNotNull(dispute.getResolvedDate());
    }

    @Test
    void adjudicate_reject_shouldTransitionToRejected() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.adjudicate(AdjudicateDecision.REJECT, "Reject reason");

        assertEquals(DisputeStatus.REJECTED, dispute.getStatus());
        assertEquals(AdjudicateDecision.REJECT, dispute.getDecision());
    }

    @Test
    void adjudicate_notOpen_shouldThrow() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();

        assertThrows(IllegalStateException.class, () ->
            dispute.adjudicate(AdjudicateDecision.EXECUTE, ""));
    }

    @Test
    void isOpen_shouldReturnTrueOnlyWhenOpen() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        assertTrue(dispute.isOpen());

        dispute.startProcessing();
        assertFalse(dispute.isOpen());
    }

    @Test
    void isParty_shouldReturnTrueForParticipants() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());

        assertTrue(dispute.isParty(10L));
        assertTrue(dispute.isParty(20L));
        assertFalse(dispute.isParty(30L));
        assertFalse(dispute.isParty(null));
    }

    @Test
    void startProcessing_shouldChangeStatus() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();
        assertEquals(DisputeStatus.PROCESSING, dispute.getStatus());
    }

    // ==================== 自动流转测试 ====================

    @Test
    void isExpiredOpen_recentDispute_shouldReturnFalse() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        assertFalse(dispute.isExpiredOpen());
    }

    @Test
    void isExpiredOpen_oldDispute_shouldReturnTrue() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(8));
        assertTrue(dispute.isExpiredOpen());
    }

    @Test
    void autoTransitionToProcessing_shouldChangeStatus() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(8));
        dispute.autoTransitionToProcessing();

        assertEquals(DisputeStatus.PROCESSING, dispute.getStatus());
        assertNotNull(dispute.getResolution());
        assertTrue(dispute.getResolution().contains("自动转入处理中"));
    }

    @Test
    void autoTransitionToProcessing_notOpen_shouldThrow() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();
        assertThrows(IllegalStateException.class, () -> dispute.autoTransitionToProcessing());
    }

    @Test
    void isExpiredProcessing_recentProcessing_shouldReturnFalse() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();
        assertFalse(dispute.isExpiredProcessing());
    }

    @Test
    void isExpiredProcessing_oldProcessing_shouldReturnTrue() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(11));
        dispute.startProcessing(); // 仅设状态
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(11)); // startProcessing 不覆盖
        assertTrue(dispute.isExpiredProcessing());
    }

    @Test
    void autoResolve_shouldTransitionToResolved() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();
        dispute.autoResolve();

        assertEquals(DisputeStatus.RESOLVED, dispute.getStatus());
        assertEquals(AdjudicateDecision.EXECUTE, dispute.getDecision());
        assertNotNull(dispute.getResolution());
        assertNotNull(dispute.getResolvedDate());
    }

    @Test
    void autoResolve_notProcessing_shouldThrow() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        assertThrows(IllegalStateException.class, () -> dispute.autoResolve());
    }

    @Test
    void needsAutoTransition_expiredOpen_shouldReturnTrue() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(8));
        assertTrue(dispute.needsAutoTransition());
    }

    @Test
    void needsAutoTransition_expiredProcessing_shouldReturnTrue() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(11));
        dispute.startProcessing();
        dispute.setCreatedDate(java.time.LocalDateTime.now().minusDays(11));
        assertTrue(dispute.needsAutoTransition());
    }

    @Test
    void needsAutoTransition_freshOpen_shouldReturnFalse() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        assertFalse(dispute.needsAutoTransition());
    }

    // === reconcile ===

    @Test
    void reconcile_open_shouldResolve() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.reconcile();

        assertEquals(DisputeStatus.RESOLVED, dispute.getStatus());
        assertEquals("双方已达成和解", dispute.getResolution());
        assertNotNull(dispute.getResolvedDate());
    }

    @Test
    void reconcile_notOpen_shouldThrow() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();

        assertThrows(IllegalStateException.class, () -> dispute.reconcile());
    }

    // === withdraw ===

    @Test
    void withdraw_open_shouldReject() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.withdraw();

        assertEquals(DisputeStatus.REJECTED, dispute.getStatus());
        assertEquals("投诉方已撤回纠纷", dispute.getResolution());
        assertNotNull(dispute.getResolvedDate());
    }

    @Test
    void withdraw_notOpen_shouldThrow() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.startProcessing();

        assertThrows(IllegalStateException.class, () -> dispute.withdraw());
    }

    // === deprecated resolve/reject ===

    @Test
    void resolveDispute_shouldSetResolved() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.resolveDispute("已解决");

        assertEquals(DisputeStatus.RESOLVED, dispute.getStatus());
        assertEquals("已解决", dispute.getResolution());
        assertNotNull(dispute.getResolvedDate());
    }

    @Test
    void rejectDispute_shouldSetRejected() {
        Dispute dispute = new Dispute(100L, 10L, 20L, "reason", List.of());
        dispute.rejectDispute("已驳回");

        assertEquals(DisputeStatus.REJECTED, dispute.getStatus());
        assertEquals("已驳回", dispute.getResolution());
        assertNotNull(dispute.getResolvedDate());
    }
}
