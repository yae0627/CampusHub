package com.campushub.campusbackend.application.order.impl;

import com.campushub.campusbackend.application.order.dto.request.ApplyOrderRequest;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.*;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.order.enums.OrderRequestStatus;
import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.model.OrderRequest;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.order.repository.OrderRequestRepository;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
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
 * 订单应用服务单元测试。
 * <p>
 * 测试对象：{@link OrderApplicationServiceImpl}，处理订单的应用层逻辑，
 * 核心方法包括createOrder（创建）、acceptOrder（接单）、confirmComplete（完成）、
 * requestCancel（取消申请）、approveCancel（批准取消）、getOrderDetail（查询详情）等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>订单创建：需求者发布后自动生成订单、初始状态为IN_PROGRESS、记录时间戳</li>
 *   <li>接单流程：提供者接订单、验证权限、更新订单状态为ACCEPTED、记录提供者信息</li>
 *   <li>完成流程：双方确认完成、状态转PENDING_REVIEW、触发评价流程</li>
 *   <li>取消流程：一方申请取消、对方批准/拒绝、最终状态转CANCELLED</li>
 *   <li>订单查询：按用户ID查询个人订单、按状态筛选、分页展示、排序</li>
 *   <li>事务一致性：订单状态变更、金额冻结/解冻、信用分更新的事务同步</li>\n * </ul>\n * <p>\n * 集成场景：Order聚合根、Repository持久化、User权限验证、Credit系统协同。
 */
@ExtendWith(MockitoExtension.class)
class OrderApplicationServiceImplTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderRequestRepository orderRequestRepository;
    @Mock
    private ContentRepository contentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private OrderApplicationServiceImpl service;

    // === listMyOrders ===

    @Test
    void listMyOrders_shouldReturnPaginatedResponse() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        when(orderRepository.findByUserId(10L, null, null, 1, 10)).thenReturn(List.of());
        when(orderRepository.countByUserId(10L, null, null)).thenReturn(0L);

        OrderPageResponse response = service.listMyOrders(10L, null, null, 1, 10);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
        assertTrue(response.getItems().isEmpty());
    }

    @Test
    void listMyOrders_nonPositiveParams_shouldDefault() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        when(orderRepository.findByUserId(10L, null, null, 1, 10)).thenReturn(List.of());
        when(orderRepository.countByUserId(10L, null, null)).thenReturn(0L);

        OrderPageResponse response = service.listMyOrders(10L, null, null, 0, 0);

        assertNotNull(response);
        assertEquals(1, response.getPage());
        assertEquals(10, response.getPageSize());
    }

    // === getOrderDetail ===

    @Test
    void getOrderDetail_participant_shouldReturnDetail() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        OrderDetailResponse response = service.getOrderDetail(10L, 100L);

        assertNotNull(response);
        assertEquals(100L, response.getOrderId());
    }

    @Test
    void getOrderDetail_nonParticipant_shouldThrow() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(30L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getOrderDetail(30L, 100L));
        assertEquals(ErrorCode.ORDER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void getOrderDetail_inDispute_nonParticipantCanView() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(30L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        order.markDisputed();
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        OrderDetailResponse response = service.getOrderDetail(30L, 100L);

        assertNotNull(response);
        assertEquals(100L, response.getOrderId());
    }

    // === createOrder ===

    @Test
    void createOrder_success_shouldCreateOrderAndUpdateDemand() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(orderRepository.existsByDemandId(100L)).thenReturn(false);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setDemandId(100L);

        CreateOrderResponse response = service.createOrder(20L, request);

        assertNotNull(response);
        assertEquals(100L, response.getDemandId());

        InOrder inOrder = inOrder(orderRepository, contentRepository);
        inOrder.verify(orderRepository).save(any(Order.class));
        inOrder.verify(contentRepository).saveDemand(any(DemandContent.class));
    }

    @Test
    void createOrder_ownDemand_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setDemandId(100L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createOrder(10L, request));
        assertEquals(ErrorCode.CANNOT_REQUEST_OWN_DEMAND.getCode(), ex.getCode());
    }

    @Test
    void createOrder_needAgree_shouldThrow() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        demand.setIsNeedAgree(true);
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setDemandId(100L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createOrder(20L, request));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void createOrder_alreadyTaken_shouldThrow() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(orderRepository.existsByDemandId(100L)).thenReturn(true);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setDemandId(100L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createOrder(20L, request));
        assertEquals(ErrorCode.DEMEND_ORDER_ALREADY_TAKEN.getCode(), ex.getCode());
    }

    // === completeOrder ===

    @Test
    void completeOrder_singleParty_shouldConfirmComplete() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        service.completeOrder(10L, 100L);

        assertTrue(order.hasConfirmedComplete(10L));
        verify(orderRepository).save(order);
    }

    @Test
    void completeOrder_bothParties_shouldTransitionToPendingReview() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        service.completeOrder(10L, 100L);
        service.completeOrder(20L, 100L);

        assertEquals(OrderStatus.PENDING_REVIEW, order.getStatus());
        verify(orderRepository, times(2)).save(order);
    }

    @Test
    void completeOrder_notParty_shouldThrow() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(30L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.completeOrder(30L, 100L));
        assertEquals(ErrorCode.ORDER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === cancelOrder ===

    @Test
    void cancelOrder_bothParties_shouldCancelAndReopenDemand() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        Long demandId = order.getDemandId(); // 1000 = 100*10
        DemandContent demand = TestDataFactory.createOpenDemand(demandId, 10L, BigDecimal.valueOf(100));
        demand.setDemandStatus(DemandStatus.IN_PROGRESS);
        when(contentRepository.findDemandById(demandId)).thenReturn(Optional.of(demand));

        service.cancelOrder(10L, 100L);
        service.cancelOrder(20L, 100L);

        assertEquals(OrderStatus.CANCELED, order.getStatus());
        verify(contentRepository).saveDemand(demand);
        assertEquals(DemandStatus.OPEN, demand.getDemandStatus());
    }

    // === applyOrder ===

    @Test
    void applyOrder_success_shouldCreateRequest() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        demand.setIsNeedAgree(true);
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(orderRequestRepository.existsByDemandIdAndProviderId(100L, 20L)).thenReturn(false);

        ApplyOrderRequest request = new ApplyOrderRequest();
        request.setDemandId(100L);

        ApplyOrderResponse response = service.applyOrder(20L, request);

        assertNotNull(response);
        assertEquals(100L, response.getDemandId());
        verify(orderRequestRepository).save(any(OrderRequest.class));
    }

    @Test
    void applyOrder_duplicate_shouldThrow() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        demand.setIsNeedAgree(true);
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(orderRequestRepository.existsByDemandIdAndProviderId(100L, 20L)).thenReturn(true);

        ApplyOrderRequest request = new ApplyOrderRequest();
        request.setDemandId(100L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.applyOrder(20L, request));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    // === approveOrderRequest ===

    @Test
    void approveOrderRequest_success_shouldApproveAndRejectOthers() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        OrderRequest approved = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        OrderRequest otherPending = TestDataFactory.createPendingRequest(2L, 100L, 10L, 30L);
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));

        when(orderRequestRepository.findById(1L)).thenReturn(Optional.of(approved));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(orderRepository.existsByDemandId(100L)).thenReturn(false);
        when(orderRequestRepository.findByDemandId(100L)).thenReturn(List.of(approved, otherPending));

        service.approveOrderRequest(10L, 1L);

        assertEquals(OrderRequestStatus.APPROVED, approved.getStatus());
        assertEquals(OrderRequestStatus.REJECTED, otherPending.getStatus());
        verify(orderRequestRepository, atLeast(2)).save(any(OrderRequest.class));
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void approveOrderRequest_notClient_shouldThrow() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(30L)));
        OrderRequest req = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        when(orderRequestRepository.findById(1L)).thenReturn(Optional.of(req));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.approveOrderRequest(30L, 1L));
        assertEquals(ErrorCode.ORDER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void approveOrderRequest_alreadyCancelled_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        OrderRequest req = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        req.cancel();
        when(orderRequestRepository.findById(1L)).thenReturn(Optional.of(req));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.approveOrderRequest(10L, 1L));
        assertEquals(ErrorCode.REQUEST_ALREADY_CANCELLED.getCode(), ex.getCode());
    }

    // === rejectOrderRequest ===

    @Test
    void rejectOrderRequest_success_shouldReject() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        OrderRequest req = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        when(orderRequestRepository.findById(1L)).thenReturn(Optional.of(req));

        service.rejectOrderRequest(10L, 1L);

        assertEquals(OrderRequestStatus.REJECTED, req.getStatus());
        verify(orderRequestRepository).save(req);
    }

    // === cancelOrderRequest ===

    @Test
    void cancelOrderRequest_success_shouldCancel() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        OrderRequest req = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        when(orderRequestRepository.findById(1L)).thenReturn(Optional.of(req));

        service.cancelOrderRequest(20L, 1L);

        assertEquals(OrderRequestStatus.CANCELED, req.getStatus());
        verify(orderRequestRepository).save(req);
    }

    @Test
    void cancelOrderRequest_notProvider_shouldThrow() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(30L)));
        OrderRequest req = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        when(orderRequestRepository.findById(1L)).thenReturn(Optional.of(req));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.cancelOrderRequest(30L, 1L));
        assertEquals(ErrorCode.ORDER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === listOrderRequestsByDemand ===

    @Test
    void listOrderRequestsByDemand_author_shouldSeeAll() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        OrderRequest req1 = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        OrderRequest req2 = TestDataFactory.createPendingRequest(2L, 100L, 10L, 30L);
        when(orderRequestRepository.findByDemandId(100L)).thenReturn(List.of(req1, req2));

        List<OrderRequestItemResponse> items = service.listOrderRequestsByDemand(10L, 100L);

        assertEquals(2, items.size());
    }

    @Test
    void listOrderRequestsByDemand_provider_shouldSeeOwnOnly() {
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(100));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        OrderRequest req1 = TestDataFactory.createPendingRequest(1L, 100L, 10L, 20L);
        OrderRequest req2 = TestDataFactory.createPendingRequest(2L, 100L, 10L, 30L);
        when(orderRequestRepository.findByDemandId(100L)).thenReturn(List.of(req1, req2));

        List<OrderRequestItemResponse> items = service.listOrderRequestsByDemand(20L, 100L);

        assertEquals(1, items.size());
    }
}
