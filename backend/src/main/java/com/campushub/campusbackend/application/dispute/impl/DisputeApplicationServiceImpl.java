package com.campushub.campusbackend.application.dispute.impl;

import com.campushub.campusbackend.application.dispute.dto.request.AdjudicateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.VoteDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.response.AdjudicateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.CreateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputeDetailResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputeListItemResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputePageResponse;
import com.campushub.campusbackend.application.dispute.dto.response.VoteDisputeResponse;
import com.campushub.campusbackend.application.dispute.service.DisputeApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.dispute.enums.VoteType;
import com.campushub.campusbackend.domain.dispute.model.Dispute;
import com.campushub.campusbackend.domain.dispute.model.DisputeVote;
import com.campushub.campusbackend.domain.dispute.repository.DisputeRepository;
import com.campushub.campusbackend.domain.dispute.repository.DisputeVoteRepository;
import com.campushub.campusbackend.domain.dispute.event.DisputeCompletedEvent;
import com.campushub.campusbackend.domain.dispute.event.DisputeCreatedEvent;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 纠纷应用服务实现。
 */
@Service
public class DisputeApplicationServiceImpl implements DisputeApplicationService {

    private static final int MAX_REASON_LENGTH = 500;

    private final DisputeRepository disputeRepository;
    private final DisputeVoteRepository disputeVoteRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ContentRepository contentRepository;
    private final DomainEventPublisher eventPublisher;

    public DisputeApplicationServiceImpl(DisputeRepository disputeRepository,
                                          DisputeVoteRepository disputeVoteRepository,
                                          OrderRepository orderRepository,
                                          UserRepository userRepository,
                                          ContentRepository contentRepository,
                                          DomainEventPublisher eventPublisher) {
        this.disputeRepository = disputeRepository;
        this.disputeVoteRepository = disputeVoteRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.contentRepository = contentRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public CreateDisputeResponse createDispute(Long currentUserId, CreateDisputeRequest request) {
        validateCreateRequest(request);

        Order order = orderRepository.findById(request.getOrderId())
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        // 只有订单参与方可以发起纠纷
        if (!order.getClientId().equals(currentUserId) && !order.getProviderId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.DISPUTE_ACCESS_DENIED, "只有订单参与方可以发起纠纷");
        }

        // 同一订单只能有一个进行中的纠纷
        if (disputeRepository.existsByOrderId(request.getOrderId())) {
            throw new BusinessException(ErrorCode.DISPUTE_ALREADY_EXISTS);
        }

        Long respondentId = order.getClientId().equals(currentUserId)
            ? order.getProviderId()
            : order.getClientId();

        Dispute dispute = new Dispute(
            request.getOrderId(),
            currentUserId,
            respondentId,
            request.getReason().trim(),
            request.getImages()
        );

        disputeRepository.save(dispute);

        eventPublisher.publish(new DisputeCreatedEvent(
            dispute.getDisputeId(),
            dispute.getOrderId(),
            dispute.getComplainantId(),
            dispute.getRespondentId()
        ));

        CreateDisputeResponse response = new CreateDisputeResponse();
        response.setDisputeId(dispute.getDisputeId());
        response.setOrderId(dispute.getOrderId());
        response.setStatus(dispute.getStatus().name());
        response.setCreatedDate(dispute.getCreatedDate());
        return response;
    }

    @Override
    public DisputeDetailResponse getDisputeDetail(Long currentUserId, Long disputeId) {
        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));
        tryAutoClose(dispute);
        return toDetailResponse(dispute, currentUserId);
    }

    @Override
    public DisputeDetailResponse getDisputeByOrder(Long currentUserId, Long orderId) {
        Dispute dispute = disputeRepository.findByOrderId(orderId)
            .orElse(null);

        if (dispute == null) {
            return null;
        }
        tryAutoClose(dispute);
        return toDetailResponse(dispute, currentUserId);
    }

    @Override
    public DisputePageResponse listDisputes(Long currentUserId, String scope, int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 50);

        Page<Dispute> disputePage;
        if ("my".equals(scope)) {
            disputePage = disputeRepository.findByUserId(currentUserId, PageRequest.of(safePage - 1, safePageSize));
        } else {
            disputePage = disputeRepository.findAll(PageRequest.of(safePage - 1, safePageSize));
        }

        // 批量预加载关联订单和需求，避免 N+1
        List<Long> orderIds = disputePage.getContent().stream()
            .map(Dispute::getOrderId).distinct().toList();
        Map<Long, Order> orderMap = orderRepository.findAllByIds(orderIds).stream()
            .collect(Collectors.toMap(Order::getOrderId, Function.identity()));
        Map<Long, DemandContent> demandMap = Map.of();
        if (!orderMap.isEmpty()) {
            List<Long> demandIds = orderMap.values().stream()
                .map(Order::getDemandId).distinct().toList();
            demandMap = contentRepository.findAllDemandsByIds(demandIds).stream()
                .collect(Collectors.toMap(DemandContent::getContentId, Function.identity()));
        }

        List<DisputeListItemResponse> items = new ArrayList<>();
        for (Dispute dispute : disputePage.getContent()) {
            tryAutoClose(dispute);
            DisputeListItemResponse item = new DisputeListItemResponse();
            item.setDisputeId(dispute.getDisputeId());
            item.setOrderId(dispute.getOrderId());
            item.setReason(dispute.getReason());
            item.setStatus(dispute.getStatus().name());
            item.setSupportCount(dispute.getSupportingCount());
            item.setOpposeCount(dispute.getOpposingCount());
            item.setComplainantId(dispute.getComplainantId());
            item.setComplainantName(getUserNickname(dispute.getComplainantId()));
            item.setRespondentId(dispute.getRespondentId());
            item.setRespondentName(getUserNickname(dispute.getRespondentId()));

            Order order = orderMap.get(dispute.getOrderId());
            if (order != null) {
                DemandContent demand = demandMap.get(order.getDemandId());
                if (demand != null) {
                    item.setDemandId(demand.getContentId());
                    item.setDemandTitle(demand.getTitle());
                }
            }

            item.setCreatedDate(dispute.getCreatedDate());
            items.add(item);
        }

        DisputePageResponse response = new DisputePageResponse();
        response.setItems(items);
        response.setTotal(disputePage.getTotalElements());
        response.setPage(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    @Transactional
    public VoteDisputeResponse voteDispute(Long currentUserId, Long disputeId, VoteDisputeRequest request) {
        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));
        tryAutoClose(dispute);

        if (!dispute.isOpen()) {
            throw new BusinessException(ErrorCode.DISPUTE_NOT_OPEN);
        }

        if (dispute.isParty(currentUserId)) {
            throw new BusinessException(ErrorCode.DISPUTE_PARTY_CANNOT_VOTE);
        }

        VoteType voteType = parseVoteType(request.getType());

        Optional<DisputeVote> existingVote = disputeVoteRepository
            .findByDisputeIdAndVoterId(disputeId, currentUserId);

        if (existingVote.isPresent()) {
            // 覆盖式投票：先撤销旧票，再投新票
            DisputeVote oldVote = existingVote.get();
            if (oldVote.getVoteType() == VoteType.SUPPORT) {
                dispute.revokeSupport();
            } else {
                dispute.revokeOppose();
            }
            oldVote.updateVoteType(voteType);
            disputeVoteRepository.save(oldVote);
        } else {
            DisputeVote vote = new DisputeVote(disputeId, currentUserId, voteType);
            disputeVoteRepository.save(vote);
        }

        if (voteType == VoteType.SUPPORT) {
            dispute.supportDispute();
        } else {
            dispute.opposeDispute();
        }
        disputeRepository.save(dispute);

        VoteDisputeResponse response = new VoteDisputeResponse();
        response.setDisputeId(disputeId);
        response.setSupportCount(dispute.getSupportingCount());
        response.setOpposeCount(dispute.getOpposingCount());
        response.setMyVote(voteType.name());
        return response;
    }

    @Override
    @Transactional
    public VoteDisputeResponse revokeVote(Long currentUserId, Long disputeId) {
        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));

        DisputeVote vote = disputeVoteRepository.findByDisputeIdAndVoterId(disputeId, currentUserId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_VOTE_NOT_FOUND));

        if (vote.getVoteType() == VoteType.SUPPORT) {
            dispute.revokeSupport();
        } else {
            dispute.revokeOppose();
        }

        disputeVoteRepository.deleteByDisputeIdAndVoterId(disputeId, currentUserId);
        disputeRepository.save(dispute);

        VoteDisputeResponse response = new VoteDisputeResponse();
        response.setDisputeId(disputeId);
        response.setSupportCount(dispute.getSupportingCount());
        response.setOpposeCount(dispute.getOpposingCount());
        response.setMyVote(null);
        return response;
    }

    @Override
    public DisputePageResponse listDisputesByAdmin(String status, int page, int pageSize, Long adminId) {
        requireAdmin(adminId);
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 50);

        Page<Dispute> disputePage = disputeRepository.findAll(PageRequest.of(safePage - 1, safePageSize));
        List<Dispute> disputes = disputePage.getContent();

        // 批量预加载用户昵称，避免 N+1
        Map<Long, String> userNameMap = buildUserNameMap(disputes);

        List<DisputeListItemResponse> items = new ArrayList<>();
        for (Dispute dispute : disputes) {
            tryAutoClose(dispute);
            items.add(toAdminListItem(dispute, userNameMap));
        }

        DisputePageResponse response = new DisputePageResponse();
        response.setItems(items);
        response.setTotal(disputePage.getTotalElements());
        response.setPage(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    public DisputeDetailResponse getDisputeDetailByAdmin(Long disputeId, Long adminId) {
        requireAdmin(adminId);
        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));
        tryAutoClose(dispute);
        return toAdminDetailResponse(dispute);
    }

    @Override
    @Transactional
    public AdjudicateDisputeResponse adjudicateDispute(Long disputeId, AdjudicateDisputeRequest request, Long adminId) {
        requireAdmin(adminId);
        if (request == null || request.getDecision() == null || request.getDecision().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "decision 不能为空");
        }

        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));
        tryAutoClose(dispute);

        if (!dispute.isOpen()) {
            throw new BusinessException(ErrorCode.DISPUTE_NOT_OPEN);
        }

        AdjudicateDecision decision = parseDecision(request.getDecision());
        dispute.adjudicate(decision, trimToNull(request.getReason()));
        disputeRepository.save(dispute);

        // 发布纠纷裁定事件，供后续处理
        eventPublisher.publish(new DisputeCompletedEvent(
            dispute.getDisputeId(),
            dispute.getOrderId(),
            dispute.getComplainantId(),
            dispute.getRespondentId(),
            dispute.getStatus(),
            dispute.getResolution(),
            dispute.getSupportingCount(),
            dispute.getOpposingCount(),
            dispute.getResolvedDate(),
            dispute.getDecision()
        ));

        AdjudicateDisputeResponse response = new AdjudicateDisputeResponse();
        response.setDisputeId(dispute.getDisputeId());
        response.setStatus(dispute.getStatus().name());
        response.setDecision(dispute.getDecision().name());
        response.setResolvedDate(dispute.getResolvedDate());
        return response;
    }

    @Override
    @Transactional
    public AdjudicateDisputeResponse reconcileDispute(Long currentUserId, Long disputeId) {
        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));
        tryAutoClose(dispute);

        if (!dispute.isOpen()) {
            throw new BusinessException(ErrorCode.DISPUTE_NOT_OPEN);
        }
        if (!Objects.equals(currentUserId, dispute.getComplainantId())) {
            throw new BusinessException(ErrorCode.DISPUTE_ACCESS_DENIED, "只有投诉方可以发起和解");
        }

        dispute.reconcile();
        disputeRepository.save(dispute);

        eventPublisher.publish(new DisputeCompletedEvent(
            dispute.getDisputeId(), dispute.getOrderId(),
            dispute.getComplainantId(), dispute.getRespondentId(),
            dispute.getStatus(), dispute.getResolution(),
            dispute.getSupportingCount(), dispute.getOpposingCount(),
            dispute.getResolvedDate(), null, true));

        AdjudicateDisputeResponse response = new AdjudicateDisputeResponse();
        response.setDisputeId(dispute.getDisputeId());
        response.setStatus(dispute.getStatus().name());
        response.setResolvedDate(dispute.getResolvedDate());
        return response;
    }

    @Override
    @Transactional
    public AdjudicateDisputeResponse withdrawDispute(Long currentUserId, Long disputeId) {
        Dispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.DISPUTE_NOT_FOUND));
        tryAutoClose(dispute);

        if (!dispute.isOpen()) {
            throw new BusinessException(ErrorCode.DISPUTE_NOT_OPEN);
        }
        if (!Objects.equals(currentUserId, dispute.getComplainantId())) {
            throw new BusinessException(ErrorCode.DISPUTE_ACCESS_DENIED, "只有投诉方可以撤回纠纷");
        }

        dispute.withdraw();
        disputeRepository.save(dispute);

        eventPublisher.publish(new DisputeCompletedEvent(
            dispute.getDisputeId(), dispute.getOrderId(),
            dispute.getComplainantId(), dispute.getRespondentId(),
            dispute.getStatus(), dispute.getResolution(),
            dispute.getSupportingCount(), dispute.getOpposingCount(),
            dispute.getResolvedDate(), null, true));

        AdjudicateDisputeResponse response = new AdjudicateDisputeResponse();
        response.setDisputeId(dispute.getDisputeId());
        response.setStatus(dispute.getStatus().name());
        response.setResolvedDate(dispute.getResolvedDate());
        return response;
    }

    // ---------- 懒更新 ----------

    /**
     * 懒更新：根据纠纷的过期状态自动推进到下一步。
     * OPEN 超 7 天 → PROCESSING；PROCESSING 超 10 天 → RESOLVED。
     */
    private void tryAutoClose(Dispute dispute) {
        if (dispute.isExpiredOpen()) {
            dispute.autoTransitionToProcessing();
            disputeRepository.save(dispute);
            eventPublisher.publish(buildAutoCloseEvent(dispute));
        } else if (dispute.isExpiredProcessing()) {
            dispute.autoResolve();
            disputeRepository.save(dispute);
            eventPublisher.publish(buildAutoCloseEvent(dispute));
        }
    }

    private DisputeCompletedEvent buildAutoCloseEvent(Dispute dispute) {
        return new DisputeCompletedEvent(
            dispute.getDisputeId(), dispute.getOrderId(),
            dispute.getComplainantId(), dispute.getRespondentId(),
            dispute.getStatus(), dispute.getResolution(),
            dispute.getSupportingCount(), dispute.getOpposingCount(),
            dispute.getResolvedDate(), dispute.getDecision()
        );
    }

    // ---------- 私有方法 ----------

    private void validateCreateRequest(CreateDisputeRequest request) {
        if (request.getOrderId() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "订单ID不能为空");
        }
        if (request.getReason() == null || request.getReason().isBlank()) {
            throw new BusinessException(ErrorCode.DISPUTE_REASON_BLANK);
        }
        if (request.getReason().trim().length() > MAX_REASON_LENGTH) {
            throw new BusinessException(ErrorCode.DISPUTE_REASON_TOO_LONG);
        }
    }

    private VoteType parseVoteType(String type) {
        if (type == null || type.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "投票类型不能为空");
        }
        try {
            return VoteType.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "无效的投票类型，应为 SUPPORT 或 OPPOSE");
        }
    }

    private DisputeDetailResponse toDetailResponse(Dispute dispute, Long currentUserId) {
        DisputeDetailResponse response = buildCommonDetail(dispute);
        response.setDecision(dispute.getDecision() != null ? dispute.getDecision().name() : null);
        response.setAdjudicateReason(dispute.getAdjudicateReason());

        // 查询当前用户的投票
        disputeVoteRepository.findByDisputeIdAndVoterId(dispute.getDisputeId(), currentUserId)
            .ifPresentOrElse(
                vote -> response.setMyVote(vote.getVoteType().name()),
                () -> response.setMyVote(null)
            );

        return response;
    }

    private DisputeDetailResponse toAdminDetailResponse(Dispute dispute) {
        DisputeDetailResponse response = buildCommonDetail(dispute);
        response.setDecision(dispute.getDecision() != null ? dispute.getDecision().name() : null);
        response.setAdjudicateReason(dispute.getAdjudicateReason());
        return response;
    }

    private DisputeDetailResponse buildCommonDetail(Dispute dispute) {
        DisputeDetailResponse response = new DisputeDetailResponse();
        response.setDisputeId(dispute.getDisputeId());
        response.setOrderId(dispute.getOrderId());
        response.setReason(dispute.getReason());
        response.setImages(dispute.getImages());
        response.setStatus(dispute.getStatus().name());
        response.setSupportCount(dispute.getSupportingCount());
        response.setOpposeCount(dispute.getOpposingCount());
        response.setComplainantId(dispute.getComplainantId());
        response.setComplainantName(getUserNickname(dispute.getComplainantId()));
        response.setRespondentId(dispute.getRespondentId());
        response.setRespondentName(getUserNickname(dispute.getRespondentId()));
        response.setResolution(dispute.getResolution());
        response.setCreatedDate(dispute.getCreatedDate());
        response.setResolvedDate(dispute.getResolvedDate());

        orderRepository.findById(dispute.getOrderId()).ifPresent(order ->
            contentRepository.findDemandById(order.getDemandId()).ifPresent(demand -> {
                response.setDemandId(demand.getContentId());
                response.setDemandTitle(demand.getTitle());
            })
        );
        return response;
    }

    private DisputeListItemResponse toAdminListItem(Dispute dispute, Map<Long, String> userNameMap) {
        DisputeListItemResponse item = new DisputeListItemResponse();
        item.setDisputeId(dispute.getDisputeId());
        item.setOrderId(dispute.getOrderId());
        item.setReason(dispute.getReason());
        item.setStatus(dispute.getStatus().name());
        item.setSupportCount(dispute.getSupportingCount());
        item.setOpposeCount(dispute.getOpposingCount());
        item.setComplainantName(userNameMap.getOrDefault(dispute.getComplainantId(), "未知用户"));
        item.setRespondentName(userNameMap.getOrDefault(dispute.getRespondentId(), "未知用户"));
        item.setDecision(dispute.getDecision() != null ? dispute.getDecision().name() : null);
        item.setAdjudicateReason(dispute.getAdjudicateReason());
        item.setCreatedDate(dispute.getCreatedDate());
        item.setResolvedDate(dispute.getResolvedDate());
        return item;
    }

    private Map<Long, String> buildUserNameMap(List<Dispute> disputes) {
        Set<Long> userIds = new HashSet<>();
        for (Dispute dispute : disputes) {
            if (dispute.getComplainantId() != null) {
                userIds.add(dispute.getComplainantId());
            }
            if (dispute.getRespondentId() != null) {
                userIds.add(dispute.getRespondentId());
            }
        }
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findAllByIds(new ArrayList<>(userIds)).stream()
            .collect(Collectors.toMap(User::getUserId, User::getNickname));
    }

    private void requireAdmin(Long adminId) {
        User adminUser = userRepository.findById(adminId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        if (adminUser.getIdentity() != Identity.ADMIN) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
    }

    private AdjudicateDecision parseDecision(String decision) {
        try {
            return AdjudicateDecision.valueOf(decision.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "不支持的 decision：" + decision + "，可选值为 EXECUTE / REJECT");
        }
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String getUserNickname(Long userId) {
        if (userId == null) {
            return "未知用户";
        }
        return userRepository.findById(userId)
            .map(User::getNickname)
            .orElse("未知用户");
    }
}
