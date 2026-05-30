package com.campushub.campusbackend.application.dispute.impl;

import com.campushub.campusbackend.application.dispute.dto.request.AdjudicateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.VoteDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.response.*;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.DisputeStatus;
import com.campushub.campusbackend.domain.dispute.enums.VoteType;
import com.campushub.campusbackend.domain.dispute.model.Dispute;
import com.campushub.campusbackend.domain.dispute.model.DisputeVote;
import com.campushub.campusbackend.domain.dispute.repository.DisputeRepository;
import com.campushub.campusbackend.domain.dispute.repository.DisputeVoteRepository;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 纠纷应用服务单元测试。
 * <p>
 * 测试对象：{@link DisputeApplicationServiceImpl}，处理用户投诉与纠纷的应用层逻辑，
 * 包括投诉创建、附件上传、纠纷处理流程、状态查询等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>投诉创建：验证投诉者身份、关联订单/内容、投诉理由、附件上传</li>
 *   <li>纠纷流转：从PENDING→PROCESSING（管理员接单）→RESOLVED（处理）/REJECTED（驳回）</li>
 *   <li>结果通知：纠纷完成后，通知双方处理结果、更新相关数据（如退款）</li>
 *   <li>查询统计：用户投诉历史、纠纷状态统计、处理耗时统计</li>
 * </ul>
 * <p>
 * 集成场景：投诉保存、订单关联、消息通知、信用扣分等业务协同。
 */
@ExtendWith(MockitoExtension.class)
class DisputeApplicationServiceImplTest {

    @Mock
    private DisputeRepository disputeRepository;
    @Mock
    private DisputeVoteRepository disputeVoteRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private DisputeApplicationServiceImpl service;

    // === createDispute ===

    @Test
    void createDispute_success_shouldSaveDispute() {
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(disputeRepository.existsByOrderId(100L)).thenReturn(false);

        CreateDisputeRequest request = createDisputeRequest(100L, "Issue with the order");

        CreateDisputeResponse response = service.createDispute(10L, request);

        assertNotNull(response);
        verify(disputeRepository).save(any(Dispute.class));
    }

    @Test
    void createDispute_notParty_shouldThrow() {
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        CreateDisputeRequest request = createDisputeRequest(100L, "Issue");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createDispute(30L, request));
        assertEquals(ErrorCode.DISPUTE_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void createDispute_duplicate_shouldThrow() {
        Order order = TestDataFactory.createInProgressOrder(100L, 10L, 20L);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(disputeRepository.existsByOrderId(100L)).thenReturn(true);

        CreateDisputeRequest request = createDisputeRequest(100L, "Issue");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createDispute(10L, request));
        assertEquals(ErrorCode.DISPUTE_ALREADY_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void createDispute_blankReason_shouldThrow() {
        CreateDisputeRequest request = createDisputeRequest(100L, "");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createDispute(10L, request));
        assertEquals(ErrorCode.DISPUTE_REASON_BLANK.getCode(), ex.getCode());
    }

    // === getDisputeDetail ===

    @Test
    void getDisputeDetail_found_shouldReturnDetail() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        DisputeDetailResponse response = service.getDisputeDetail(10L, 1L);

        assertNotNull(response);
        assertEquals(1L, response.getDisputeId());
    }

    @Test
    void getDisputeDetail_notFound_shouldThrow() {
        when(disputeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.getDisputeDetail(10L, 1L));
    }

    // === voteDispute ===

    @Test
    void voteDispute_support_shouldCreateVote() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));
        when(disputeVoteRepository.findByDisputeIdAndVoterId(1L, 30L)).thenReturn(Optional.empty());

        VoteDisputeRequest request = new VoteDisputeRequest();
        request.setType("SUPPORT");

        VoteDisputeResponse response = service.voteDispute(30L, 1L, request);

        assertNotNull(response);
        verify(disputeVoteRepository).save(any(DisputeVote.class));
        verify(disputeRepository).save(dispute);
    }

    @Test
    void voteDispute_partyCannotVote_shouldThrow() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        VoteDisputeRequest request = new VoteDisputeRequest();
        request.setType("SUPPORT");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.voteDispute(10L, 1L, request));
        assertEquals(ErrorCode.DISPUTE_PARTY_CANNOT_VOTE.getCode(), ex.getCode());
    }

    @Test
    void voteDispute_disputeNotOpen_shouldThrow() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        dispute.startProcessing();
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        VoteDisputeRequest request = new VoteDisputeRequest();
        request.setType("SUPPORT");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.voteDispute(30L, 1L, request));
        assertEquals(ErrorCode.DISPUTE_NOT_OPEN.getCode(), ex.getCode());
    }

    // === revokeVote ===

    @Test
    void revokeVote_supportRevoke_shouldDeleteVote() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        dispute.supportDispute();
        DisputeVote vote = new DisputeVote(1L, 30L, VoteType.SUPPORT);
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));
        when(disputeVoteRepository.findByDisputeIdAndVoterId(1L, 30L)).thenReturn(Optional.of(vote));

        VoteDisputeResponse response = service.revokeVote(30L, 1L);

        assertNotNull(response);
        verify(disputeVoteRepository).deleteByDisputeIdAndVoterId(1L, 30L);
        verify(disputeRepository).save(dispute);
    }

    @Test
    void revokeVote_notFound_shouldThrow() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));
        when(disputeVoteRepository.findByDisputeIdAndVoterId(1L, 30L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.revokeVote(30L, 1L));
        assertEquals(ErrorCode.DISPUTE_VOTE_NOT_FOUND.getCode(), ex.getCode());
    }

    // === adjudicateDispute ===

    @Test
    void adjudicateDispute_execute_shouldResolveAndPublishEvent() {
        User adminUser = TestDataFactory.createAdminUser(1L);
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        AdjudicateDisputeRequest request = new AdjudicateDisputeRequest();
        request.setDecision("EXECUTE");
        request.setReason("Valid complaint");

        AdjudicateDisputeResponse response = service.adjudicateDispute(1L, request, 1L);

        assertNotNull(response);
        assertEquals(DisputeStatus.RESOLVED, dispute.getStatus());
        verify(disputeRepository).save(dispute);
        verify(eventPublisher).publish(any());
    }

    @Test
    void adjudicateDispute_notAdmin_shouldThrow() {
        User normalUser = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(normalUser));

        AdjudicateDisputeRequest request = new AdjudicateDisputeRequest();
        request.setDecision("EXECUTE");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            service.adjudicateDispute(1L, request, 1L));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void adjudicateDispute_disputeNotOpen_shouldThrow() {
        User adminUser = TestDataFactory.createAdminUser(1L);
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        dispute.adjudicate(AdjudicateDecision.EXECUTE, "Already resolved");
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        AdjudicateDisputeRequest request = new AdjudicateDisputeRequest();
        request.setDecision("EXECUTE");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            service.adjudicateDispute(1L, request, 1L));
        assertEquals(ErrorCode.DISPUTE_NOT_OPEN.getCode(), ex.getCode());
    }

    // === getDisputeByOrder ===

    @Test
    void getDisputeByOrder_found_shouldReturnDetail() {
        Dispute dispute = TestDataFactory.createOpenDispute(1L, 100L, 10L, 20L);
        when(disputeRepository.findByOrderId(100L)).thenReturn(Optional.of(dispute));

        DisputeDetailResponse response = service.getDisputeByOrder(10L, 100L);

        assertNotNull(response);
        assertEquals(1L, response.getDisputeId());
    }

    private CreateDisputeRequest createDisputeRequest(Long orderId, String reason) {
        CreateDisputeRequest request = new CreateDisputeRequest();
        request.setOrderId(orderId);
        request.setReason(reason);
        request.setImages(List.of());
        return request;
    }
}
