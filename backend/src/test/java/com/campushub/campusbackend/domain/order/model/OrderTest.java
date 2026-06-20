package com.campushub.campusbackend.domain.order.model;

import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 订单领域模型单元测试。
 * <p>
 * 测试对象：{@link Order}，订单聚合根，核心方法包括createOrder（创建）、acceptOrder（接单）、
 * confirmComplete（完成确认）、requestCancel（取消请求）等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>订单创建：验证初始状态为IN_PROGRESS、双方ID、金额、时间戳等字段正确</li>
 *   <li>接单流程：提供者接单、设置providerID、验证提供者不能是需求发起者</li>
 *   <li>完成确认：双方协议完成、状态从IN_PROGRESS→PENDING_REVIEW→COMPLETED</li>
 *   <li>取消请求与批准：订单取消流程、状态到CANCELLED</li>
 *   <li>业务规则：状态转移的合法性、重复操作的异常处理、null值检验</li>
 * </ul>
 */
class OrderTest {

    @Test
    void createOrder_shouldInitializeWithCorrectFields() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));

        assertEquals(100L, order.getDemandId());
        assertEquals(10L, order.getClientId());
        assertEquals(BigDecimal.valueOf(50), order.getReward());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertNull(order.getProviderId());
        assertEquals(0, order.getCompleteFlag());
        assertEquals(0, order.getCancelFlag());
        assertNotNull(order.getCreatedDate());
    }

    @Test
    void acceptOrder_shouldSetProviderAndDate() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertEquals(20L, order.getProviderId());
        assertNotNull(order.getAcceptedDate());
    }

    @Test
    void acceptOrder_alreadyHasProvider_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalStateException.class, () -> order.acceptOrder(30L));
    }

    @Test
    void acceptOrder_sameAsClient_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));

        assertThrows(IllegalArgumentException.class, () -> order.acceptOrder(10L));
    }

    @Test
    void acceptOrder_nullProvider_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));

        assertThrows(NullPointerException.class, () -> order.acceptOrder(null));
    }

    @Test
    void confirmComplete_clientOnly_shouldStayInProgress() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.confirmComplete(10L);

        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertEquals(1, order.getCompleteFlag());
    }

    @Test
    void confirmComplete_providerOnly_shouldStayInProgress() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.confirmComplete(20L);

        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertEquals(2, order.getCompleteFlag());
    }

    @Test
    void confirmComplete_bothParties_shouldTransitionToPendingReview() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.confirmComplete(10L);
        order.confirmComplete(20L);

        assertEquals(OrderStatus.PENDING_REVIEW, order.getStatus());
        assertEquals(3, order.getCompleteFlag());
        assertNotNull(order.getCompletedDate());
    }

    @Test
    void confirmComplete_nonParty_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalArgumentException.class, () -> order.confirmComplete(30L));
    }

    @Test
    void confirmComplete_notInProgress_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        assertThrows(IllegalStateException.class, () -> order.confirmComplete(10L));
    }

    @Test
    void confirmReview_bothParties_shouldTransitionToCompleted() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        order.confirmReview(10L);
        order.confirmReview(20L);

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
    }

    @Test
    void confirmReview_notPendingReview_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalStateException.class, () -> order.confirmReview(10L));
    }

    @Test
    void confirmCancel_bothParties_shouldTransitionToCanceled() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.confirmCancel(10L);
        order.confirmCancel(20L);

        assertEquals(OrderStatus.CANCELED, order.getStatus());
        assertEquals(3, order.getCancelFlag());
        assertNotNull(order.getCanceledDate());
    }

    @Test
    void confirmCancel_singleParty_shouldStayInProgress() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.confirmCancel(10L);

        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertEquals(1, order.getCancelFlag());
    }

    @Test
    void canAccept_withoutProvider_shouldReturnTrue() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        assertTrue(order.canAccept());
    }

    @Test
    void canAccept_withProvider_shouldReturnFalse() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        assertFalse(order.canAccept());
    }

    @Test
    void canComplete_inProgress_shouldReturnTrue() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        assertTrue(order.canComplete());
    }

    @Test
    void canCancel_inProgress_shouldReturnTrue() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        assertTrue(order.canCancel());
    }

    @Test
    void markDisputed_shouldChangeStatus() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.markDisputed();

        assertEquals(OrderStatus.IN_DISPUTE, order.getStatus());
    }

    @Test
    void markDisputed_alreadyDisputed_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.markDisputed(); // IN_DISPUTE

        assertThrows(IllegalStateException.class, () -> order.markDisputed());
    }

    @Test
    void markDisputed_fromPendingReview_shouldSucceed() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        order.markDisputed();

        assertEquals(OrderStatus.IN_DISPUTE, order.getStatus());
    }

    @Test
    void isOrderParty_shouldReturnCorrectResult() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertTrue(order.isOrderParty(10L));
        assertTrue(order.isOrderParty(20L));
        assertFalse(order.isOrderParty(30L));
    }

    @Test
    void hasConfirmedComplete_shouldCheckFlags() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);

        assertTrue(order.hasConfirmedComplete(10L));
        assertFalse(order.hasConfirmedComplete(20L));
        assertFalse(order.hasConfirmedComplete(30L));
    }

    @Test
    void hasConfirmedCancel_shouldCheckFlags() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmCancel(20L);

        assertTrue(order.hasConfirmedCancel(20L));
        assertFalse(order.hasConfirmedCancel(10L));
        assertFalse(order.hasConfirmedCancel(30L));
    }

    @Test
    void setCompleteFlag_invalidValue_shouldThrow() {
        Order order = new Order();
        assertThrows(IllegalArgumentException.class, () -> order.setCompleteFlag(-1));
        assertThrows(IllegalArgumentException.class, () -> order.setCompleteFlag(4));
    }

    @Test
    void setCancelFlag_invalidValue_shouldThrow() {
        Order order = new Order();
        assertThrows(IllegalArgumentException.class, () -> order.setCancelFlag(-1));
        assertThrows(IllegalArgumentException.class, () -> order.setCancelFlag(4));
    }

    // === revokeComplete ===

    @Test
    void revokeComplete_clientRevokes_beforeBoth_shouldClearFlag() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);

        order.revokeComplete(10L);

        assertEquals(0, order.getCompleteFlag());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
    }

    @Test
    void revokeComplete_providerRevokes_beforeBoth_shouldClearFlag() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(20L);

        order.revokeComplete(20L);

        assertEquals(0, order.getCompleteFlag());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
    }

    @Test
    void revokeComplete_fromPendingReview_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        assertThrows(IllegalStateException.class, () -> order.revokeComplete(10L));
    }

    @Test
    void revokeComplete_notYetConfirmed_shouldDoNothing() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.revokeComplete(10L);

        assertEquals(0, order.getCompleteFlag());
    }

    @Test
    void revokeComplete_nonParty_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalArgumentException.class, () -> order.revokeComplete(30L));
    }

    // === revokeCancel ===

    @Test
    void revokeCancel_clientRevokes_shouldClearFlag() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmCancel(10L);

        order.revokeCancel(10L);

        assertEquals(0, order.getCancelFlag());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
    }

    @Test
    void revokeCancel_fromCanceled_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmCancel(10L);
        order.confirmCancel(20L); // CANCELED

        assertThrows(IllegalStateException.class, () -> order.revokeCancel(10L));
    }

    @Test
    void revokeCancel_notYetConfirmed_shouldDoNothing() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        order.revokeCancel(20L);

        assertEquals(0, order.getCancelFlag());
    }

    @Test
    void revokeCancel_nonParty_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalArgumentException.class, () -> order.revokeCancel(30L));
    }

    // === expireReview ===

    @Test
    void expireReview_fromPendingReview_shouldTransitionToCompleted() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        order.expireReview();

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
    }

    @Test
    void expireReview_notPendingReview_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalStateException.class, () -> order.expireReview());
    }

    // === confirmReview edge cases ===

    @Test
    void confirmReview_nonParty_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        assertThrows(IllegalArgumentException.class, () -> order.confirmReview(30L));
    }

    @Test
    void confirmCancel_nonParty_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);

        assertThrows(IllegalArgumentException.class, () -> order.confirmCancel(30L));
    }

    // === canComplete / canCancel when NOT in progress ===

    @Test
    void canComplete_notInProgress_shouldReturnFalse() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        assertFalse(order.canComplete());
    }

    @Test
    void canCancel_notInProgress_shouldReturnFalse() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        assertFalse(order.canCancel());
    }

    // === setter defaults / validation ===

    @Test
    void setStatus_null_shouldDefaultToInProgress() {
        Order order = new Order();
        order.setStatus(OrderStatus.COMPLETED);
        order.setStatus(null);
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
    }

    @Test
    void setCreatedDate_null_shouldDefaultToNow() {
        Order order = new Order();
        order.setCreatedDate(null);
        assertNotNull(order.getCreatedDate());
    }

    @Test
    void setPendingReviewFlag_invalidValue_shouldThrow() {
        Order order = new Order();
        assertThrows(IllegalArgumentException.class, () -> order.setPendingReviewFlag(-1));
        assertThrows(IllegalArgumentException.class, () -> order.setPendingReviewFlag(4));
    }

    // === hasConfirmedComplete edge cases ===

    @Test
    void hasConfirmedComplete_notParty_shouldReturnFalse() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);

        assertFalse(order.hasConfirmedComplete(30L));
    }

    // === hasConfirmedCancel edge cases ===

    @Test
    void hasConfirmedCancel_notParty_shouldReturnFalse() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmCancel(10L);

        assertFalse(order.hasConfirmedCancel(30L));
    }

    // === confirmCancel when not cancellable ===

    @Test
    void confirmCancel_notCancellable_shouldThrow() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        assertThrows(IllegalStateException.class, () -> order.confirmCancel(10L));
    }
}
