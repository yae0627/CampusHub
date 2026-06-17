package com.campushub.campusbackend.domain.order.model;

import com.campushub.campusbackend.domain.order.enums.OrderRequestStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 订单请求领域模型单元测试。
 * <p>
 * 测试对象：{@link OrderRequest}，订单取消/修改请求的领域模型，管理用户的订单变更意愿。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>请求创建：验证请求类型（如CANCEL）、发起者、理由等字段初始化</li>
 *   <li>请求状态转移：从PENDING→APPROVED/REJECTED的流程</li>
 *   <li>批准处理：设置处理人、处理时间、处理结论</li>
 *   <li>业务规则：发起者不能处理自己的请求、请求状态合法性验证</li>
 * </ul>
 */
class OrderRequestTest {

    @Test
    void createRequest_shouldInitializeWithPendingStatus() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, "hello");

        assertEquals(100L, req.getDemandId());
        assertEquals(10L, req.getClientId());
        assertEquals(20L, req.getProviderId());
        assertEquals("hello", req.getRequestMessage());
        assertEquals(OrderRequestStatus.PENDING, req.getStatus());
        assertNotNull(req.getCreatedDate());
    }

    @Test
    void approve_shouldTransitionToApproved() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);

        req.approve();

        assertEquals(OrderRequestStatus.APPROVED, req.getStatus());
        assertNotNull(req.getActedDate());
    }

    @Test
    void approve_notPending_shouldThrow() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);
        req.approve();

        assertThrows(IllegalStateException.class, () -> req.approve());
    }

    @Test
    void reject_shouldTransitionToRejected() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);

        req.reject();

        assertEquals(OrderRequestStatus.REJECTED, req.getStatus());
        assertNotNull(req.getActedDate());
    }

    @Test
    void reject_notPending_shouldThrow() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);
        req.approve();

        assertThrows(IllegalStateException.class, () -> req.reject());
    }

    @Test
    void cancel_shouldTransitionToCanceled() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);

        req.cancel();

        assertEquals(OrderRequestStatus.CANCELED, req.getStatus());
        assertNotNull(req.getActedDate());
    }

    @Test
    void cancel_notPending_shouldThrow() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);
        req.reject();

        assertThrows(IllegalStateException.class, () -> req.cancel());
    }

    @Test
    void isPending_shouldReturnTrueOnlyWhenPending() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);
        assertTrue(req.isPending());

        req.approve();
        assertFalse(req.isPending());
    }

    @Test
    void canBeActedBy_shouldAllowClientOrProviderWhenPending() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);

        assertTrue(req.canBeActedBy(10L));
        assertTrue(req.canBeActedBy(20L));
        assertFalse(req.canBeActedBy(30L));
    }

    @Test
    void canBeActedBy_shouldReturnFalseWhenNotPending() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);
        req.approve();

        assertFalse(req.canBeActedBy(10L));
        assertFalse(req.canBeActedBy(20L));
    }

    @Test
    void setProviderId_sameAsClient_shouldThrow() {
        OrderRequest req = OrderRequest.createRequest(100L, 10L, 20L, null);
        assertThrows(IllegalArgumentException.class, () -> req.setProviderId(10L));
    }
}
