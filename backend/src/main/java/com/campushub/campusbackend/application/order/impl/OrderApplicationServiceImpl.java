package com.campushub.campusbackend.application.order.impl;

import com.campushub.campusbackend.application.order.dto.request.ApplyOrderRequest;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.ApplyOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.CreateOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderDetailResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderListItemResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderPageResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderRequestItemResponse;
import com.campushub.campusbackend.application.order.service.OrderApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.order.enums.OrderRequestStatus;
import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.event.OrderCancelRequestedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCanceledEvent;
import com.campushub.campusbackend.domain.order.event.OrderCompleteConfirmedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCreatedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCancelRequestRevokedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCompleteRevokedEvent;
import com.campushub.campusbackend.domain.order.event.OrderPendingReviewEvent;
import com.campushub.campusbackend.domain.order.event.OrderReviewReminderEvent;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.model.OrderRequest;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.order.repository.OrderRequestRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单应用服务实现。
 */
@Service
public class OrderApplicationServiceImpl implements OrderApplicationService {

    private final OrderRepository orderRepository;
    private final OrderRequestRepository orderRequestRepository;
    private final ContentRepository contentRepository;
    private final UserRepository userRepository;
    private final DomainEventPublisher eventPublisher;

    public OrderApplicationServiceImpl(
        OrderRepository orderRepository,
        OrderRequestRepository orderRequestRepository,
        ContentRepository contentRepository,
        UserRepository userRepository,
        DomainEventPublisher eventPublisher
    ) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository cannot be null");
        this.orderRequestRepository = Objects.requireNonNull(orderRequestRepository, "orderRequestRepository cannot be null");
        this.contentRepository = Objects.requireNonNull(contentRepository, "contentRepository cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher cannot be null");
    }

    @Override
    public OrderPageResponse listMyOrders(Long currentUserId, String role, String status, int page, int pageSize) {
        requireUser(currentUserId);
        int safePage = page <= 0 ? 1 : page;
        int safePageSize = pageSize <= 0 ? 10 : pageSize;

        Boolean asPublisher = parseRole(role);
        List<Order> orders = orderRepository.findByUserId(currentUserId, asPublisher, status, safePage, safePageSize);
        long total = orderRepository.countByUserId(currentUserId, asPublisher, status);

        // 批量预加载关联数据，避免 N+1 查询
        Map<Long, DemandContent> demandMap = buildDemandMap(orders);
        Map<Long, String> userNameMap = buildUserNameMap(orders);

        List<OrderListItemResponse> items = new ArrayList<>();
        for (Order order : orders) {
            items.add(toListItem(order, demandMap, userNameMap));
        }

        OrderPageResponse response = new OrderPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    public OrderDetailResponse getOrderDetail(Long currentUserId, Long orderId) {
        requireUser(currentUserId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.isOrderParty(currentUserId) && order.getStatus() != OrderStatus.IN_DISPUTE) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }

        return toDetail(order, currentUserId);
    }

    @Override
    @Transactional
    public CreateOrderResponse createOrder(Long currentUserId, CreateOrderRequest request) {
        requireUser(currentUserId);
        Long demandId = requireDemandId(request.getDemandId());
        DemandContent demand = requireOpenDemand(demandId);

        if (Objects.equals(currentUserId, demand.getAuthorId())) {
            throw new BusinessException(ErrorCode.CANNOT_REQUEST_OWN_DEMAND);
        }
        if (Boolean.TRUE.equals(demand.getIsNeedAgree())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "该需求需要发布方审批，请先发送接单申请");
        }
        if (orderRepository.existsByDemandId(demandId)) {
            throw new BusinessException(ErrorCode.DEMEND_ORDER_ALREADY_TAKEN);
        }

        Order order = Order.createOrder(demandId, demand.getAuthorId(), demand.getReward());
        order.acceptOrder(currentUserId);
        orderRepository.save(order);

        demand.setDemandStatus(DemandStatus.IN_PROGRESS);
        contentRepository.saveDemand(demand);

        // 发布订单创建事件
        eventPublisher.publish(new OrderCreatedEvent(
            order.getOrderId(), order.getDemandId(), order.getClientId(), order.getProviderId()));

        CreateOrderResponse response = new CreateOrderResponse();
        response.setOrderId(order.getOrderId());
        response.setDemandId(order.getDemandId());
        response.setStatus(order.getStatus().name());
        return response;
    }

    @Override
    @Transactional
    public void completeOrder(Long currentUserId, Long orderId) {
        requireUser(currentUserId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.isOrderParty(currentUserId)) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!order.canComplete()) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }

        order.confirmComplete(currentUserId);
        orderRepository.save(order);

        // 双方都已确认完成 → 进入待评价状态
        if (order.getStatus() == OrderStatus.PENDING_REVIEW) {
            eventPublisher.publish(new OrderPendingReviewEvent(
                order.getOrderId(), order.getClientId(), order.getProviderId()));

            contentRepository.findDemandById(order.getDemandId()).ifPresent(demand -> {
                demand.setDemandStatus(DemandStatus.COMPLETED);
                contentRepository.saveDemand(demand);
            });
        } else {
            // 仅单方确认完成 → 通知对方确认
            Long targetUserId = order.getClientId().equals(currentUserId)
                ? order.getProviderId() : order.getClientId();
            eventPublisher.publish(new OrderCompleteConfirmedEvent(
                order.getOrderId(), order.getDemandId(), currentUserId, targetUserId));
        }
    }

    @Override
    @Transactional
    public void cancelOrder(Long currentUserId, Long orderId) {
        requireUser(currentUserId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.isOrderParty(currentUserId)) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!order.canCancel()) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }

        order.confirmCancel(currentUserId);
        orderRepository.save(order);

        // 双方都确认取消 → 订单已取消
        if (order.getStatus() == OrderStatus.CANCELED) {
            checkAndApplyPendingBan(order.getClientId());
            checkAndApplyPendingBan(order.getProviderId());

            eventPublisher.publish(new OrderCanceledEvent(
                order.getOrderId(), order.getDemandId(), order.getClientId(), order.getProviderId()));

            contentRepository.findDemandById(order.getDemandId()).ifPresent(demand -> {
                demand.setDemandStatus(DemandStatus.OPEN);
                contentRepository.saveDemand(demand);
            });
        } else {
            // 仅单方申请取消 → 通知对方确认
            Long targetUserId = order.getClientId().equals(currentUserId)
                ? order.getProviderId() : order.getClientId();
            eventPublisher.publish(new OrderCancelRequestedEvent(
                order.getOrderId(), order.getDemandId(), currentUserId, targetUserId));
        }
    }

    @Override
    @Transactional
    public ApplyOrderResponse applyOrder(Long currentUserId, ApplyOrderRequest request) {
        requireUser(currentUserId);
        Long demandId = requireDemandId(request.getDemandId());
        DemandContent demand = requireOpenDemand(demandId);

        if (Objects.equals(currentUserId, demand.getAuthorId())) {
            throw new BusinessException(ErrorCode.CANNOT_REQUEST_OWN_DEMAND);
        }
        if (!Boolean.TRUE.equals(demand.getIsNeedAgree())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "该需求无需审批，可直接接单");
        }
        if (orderRequestRepository.existsByDemandIdAndProviderId(demandId, currentUserId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "您已对该需求发送过接单申请");
        }

        OrderRequest orderRequest = OrderRequest.createRequest(
            demandId, demand.getAuthorId(), currentUserId, null);
        orderRequestRepository.save(orderRequest);

        ApplyOrderResponse response = new ApplyOrderResponse();
        response.setRequestId(orderRequest.getRequestId());
        response.setDemandId(orderRequest.getDemandId());
        response.setTakerId(String.valueOf(currentUserId));
        response.setStatus(orderRequest.getStatus().name());
        response.setCreatedDate(orderRequest.getCreatedDate());
        return response;
    }

    @Override
    public List<OrderRequestItemResponse> listOrderRequestsByDemand(Long currentUserId, Long demandId) {
        requireUser(currentUserId);
        DemandContent demand = contentRepository.findDemandById(demandId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));

        List<OrderRequest> requests = orderRequestRepository.findByDemandId(demandId);

        boolean isAuthor = Objects.equals(currentUserId, demand.getAuthorId());

        List<OrderRequestItemResponse> items = new ArrayList<>();
        for (OrderRequest req : requests) {
            if (!isAuthor && !Objects.equals(currentUserId, req.getProviderId())) {
                continue;
            }
            items.add(toRequestItem(req));
        }
        return items;
    }

    @Override
    @Transactional
    public void approveOrderRequest(Long currentUserId, Long requestId) {
        requireUser(currentUserId);
        OrderRequest orderRequest = orderRequestRepository.findById(requestId)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "接单请求不存在"));

        if (!Objects.equals(currentUserId, orderRequest.getClientId())) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!orderRequest.isPending()) {
            if (orderRequest.getStatus() == OrderRequestStatus.CANCELED) {
                throw new BusinessException(ErrorCode.REQUEST_ALREADY_CANCELLED);
            }
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_ACCEPTED);
        }

        DemandContent demand = contentRepository.findDemandById(orderRequest.getDemandId())
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));

        if (orderRepository.existsByDemandId(orderRequest.getDemandId())) {
            throw new BusinessException(ErrorCode.DEMEND_ORDER_ALREADY_TAKEN);
        }

        orderRequest.approve();
        orderRequestRepository.save(orderRequest);

        rejectOtherPendingRequests(orderRequest.getDemandId(), requestId);

        Order order = Order.createOrder(
            orderRequest.getDemandId(), orderRequest.getClientId(), demand.getReward());
        order.acceptOrder(orderRequest.getProviderId());
        orderRepository.save(order);

        demand.setDemandStatus(DemandStatus.IN_PROGRESS);
        contentRepository.saveDemand(demand);

        // 发布订单创建事件
        eventPublisher.publish(new OrderCreatedEvent(
            order.getOrderId(), order.getDemandId(), order.getClientId(), order.getProviderId()));
    }

    @Override
    @Transactional
    public void rejectOrderRequest(Long currentUserId, Long requestId) {
        requireUser(currentUserId);
        OrderRequest orderRequest = orderRequestRepository.findById(requestId)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "接单请求不存在"));

        if (!Objects.equals(currentUserId, orderRequest.getClientId())) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!orderRequest.isPending()) {
            if (orderRequest.getStatus() == OrderRequestStatus.CANCELED) {
                throw new BusinessException(ErrorCode.REQUEST_ALREADY_CANCELLED);
            }
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_ACCEPTED);
        }

        orderRequest.reject();
        orderRequestRepository.save(orderRequest);
    }

    @Override
    @Transactional
    public void cancelOrderRequest(Long currentUserId, Long requestId) {
        requireUser(currentUserId);
        OrderRequest orderRequest = orderRequestRepository.findById(requestId)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "接单请求不存在"));

        if (!Objects.equals(currentUserId, orderRequest.getProviderId())) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!orderRequest.isPending()) {
            if (orderRequest.getStatus() == OrderRequestStatus.APPROVED) {
                throw new BusinessException(ErrorCode.REQUEST_ALREADY_ACCEPTED);
            }
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_CANCELLED);
        }

        orderRequest.cancel();
        orderRequestRepository.save(orderRequest);
    }

    @Override
    @Transactional
    public void revokeComplete(Long currentUserId, Long orderId) {
        requireUser(currentUserId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.isOrderParty(currentUserId)) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!order.hasConfirmedComplete(currentUserId)) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT, "尚未确认完成，无法撤销");
        }
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT,
                "订单已进入评价阶段，不可撤销完成确认");
        }

        order.revokeComplete(currentUserId);
        orderRepository.save(order);

        Long targetUserId = order.getClientId().equals(currentUserId)
            ? order.getProviderId() : order.getClientId();
        eventPublisher.publish(new OrderCompleteRevokedEvent(
            order.getOrderId(), order.getDemandId(), currentUserId, targetUserId));
    }

    @Override
    @Transactional
    public void revokeCancel(Long currentUserId, Long orderId) {
        requireUser(currentUserId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.isOrderParty(currentUserId)) {
            throw new BusinessException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (!order.hasConfirmedCancel(currentUserId)) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT, "尚未申请取消，无法撤销");
        }
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT,
                "订单已取消，不可撤销取消申请");
        }

        order.revokeCancel(currentUserId);
        orderRepository.save(order);

        Long targetUserId = order.getClientId().equals(currentUserId)
            ? order.getProviderId() : order.getClientId();
        eventPublisher.publish(new OrderCancelRequestRevokedEvent(
            order.getOrderId(), order.getDemandId(), currentUserId, targetUserId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDetailResponse> checkPendingReviewReminders(Long currentUserId) {
        requireUser(currentUserId);
        List<Order> pendingOrders = orderRepository.findPendingReviewByUserId(currentUserId);

        List<OrderDetailResponse> reminders = new ArrayList<>();
        for (Order order : pendingOrders) {
            eventPublisher.publish(new OrderReviewReminderEvent(
                order.getOrderId(), currentUserId, order.getPendingReviewDate()));

            reminders.add(toDetail(order, currentUserId));
        }
        return reminders;
    }

    private void rejectOtherPendingRequests(Long demandId, Long approvedRequestId) {
        List<OrderRequest> requests = orderRequestRepository.findByDemandId(demandId);
        for (OrderRequest req : requests) {
            if (!req.getRequestId().equals(approvedRequestId) && req.isPending()) {
                req.reject();
                orderRequestRepository.save(req);
            }
        }
    }

    private OrderListItemResponse toListItem(Order order,
                                              Map<Long, DemandContent> demandMap,
                                              Map<Long, String> userNameMap) {
        OrderListItemResponse item = new OrderListItemResponse();
        item.setOrderId(order.getOrderId());
        item.setDemandId(order.getDemandId());
        item.setStatus(order.getStatus().name());
        item.setReward(order.getReward());
        item.setAmount(order.getReward());
        item.setPublisherId(String.valueOf(order.getClientId()));
        item.setPublisherName(userNameMap.get(order.getClientId()));
        item.setTakerId(order.getProviderId() != null ? String.valueOf(order.getProviderId()) : null);
        item.setTakerName(userNameMap.get(order.getProviderId()));
        item.setCreatedDate(order.getCreatedDate());
        item.setPendingReviewDate(order.getPendingReviewDate());

        DemandContent demand = demandMap.get(order.getDemandId());
        if (demand != null) {
            item.setDemandTitle(demand.getTitle());
            item.setLocation(demand.getLocation());
            item.setCampus(demand.getCampus() != null ? demand.getCampus().name() : null);
            item.setDeadline(demand.getDeadline());
        }

        return item;
    }

    private OrderDetailResponse toDetail(Order order, Long currentUserId) {
        OrderDetailResponse detail = new OrderDetailResponse();
        detail.setOrderId(order.getOrderId());
        detail.setDemandId(order.getDemandId());
        detail.setReward(order.getReward());
        detail.setAmount(order.getReward());
        detail.setStatus(order.getStatus().name());
        detail.setCreatedDate(order.getCreatedDate());
        detail.setCompletedDate(order.getCompletedDate());
        detail.setPendingReviewDate(order.getPendingReviewDate());
        detail.setPublisherId(String.valueOf(order.getClientId()));
        detail.setPublisherName(resolveUserName(order.getClientId()));
        detail.setTakerId(order.getProviderId() != null ? String.valueOf(order.getProviderId()) : null);
        detail.setTakerName(resolveUserName(order.getProviderId()));

        contentRepository.findDemandById(order.getDemandId()).ifPresent(demand -> {
            detail.setDemandTitle(demand.getTitle());
            detail.setDeadline(demand.getDeadline());
        });

        detail.setMyComplete(order.hasConfirmedComplete(currentUserId));
        detail.setPeerComplete(computePeerComplete(order, currentUserId));
        detail.setMyCancel(order.hasConfirmedCancel(currentUserId));
        detail.setPeerCancel(computePeerCancel(order, currentUserId));
        detail.setMyReviewed(hasReviewed(order, currentUserId));
        detail.setPeerReviewed(computePeerReviewed(order, currentUserId));

        return detail;
    }

    private boolean computePeerComplete(Order order, Long currentUserId) {
        if (Objects.equals(currentUserId, order.getClientId())) {
            return (order.getCompleteFlag() & 2) != 0;
        }
        if (Objects.equals(currentUserId, order.getProviderId())) {
            return (order.getCompleteFlag() & 1) != 0;
        }
        return false;
    }

    private boolean computePeerCancel(Order order, Long currentUserId) {
        if (Objects.equals(currentUserId, order.getClientId())) {
            return (order.getCancelFlag() & 2) != 0;
        }
        if (Objects.equals(currentUserId, order.getProviderId())) {
            return (order.getCancelFlag() & 1) != 0;
        }
        return false;
    }

    private boolean hasReviewed(Order order, Long currentUserId) {
        if (Objects.equals(currentUserId, order.getClientId())) {
            return (order.getPendingReviewFlag() & 1) != 0;
        }
        if (Objects.equals(currentUserId, order.getProviderId())) {
            return (order.getPendingReviewFlag() & 2) != 0;
        }
        return false;
    }

    private boolean computePeerReviewed(Order order, Long currentUserId) {
        if (Objects.equals(currentUserId, order.getClientId())) {
            return (order.getPendingReviewFlag() & 2) != 0;
        }
        if (Objects.equals(currentUserId, order.getProviderId())) {
            return (order.getPendingReviewFlag() & 1) != 0;
        }
        return false;
    }

    private OrderRequestItemResponse toRequestItem(OrderRequest req) {
        OrderRequestItemResponse item = new OrderRequestItemResponse();
        item.setRequestId(req.getRequestId());
        item.setDemandId(req.getDemandId());
        item.setTakerId(String.valueOf(req.getProviderId()));
        item.setTakerName(resolveUserName(req.getProviderId()));
        item.setStatus(req.getStatus().name());
        item.setMessage(req.getRequestMessage());
        item.setCreatedDate(req.getCreatedDate());
        return item;
    }

    private void checkAndApplyPendingBan(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            if (user.getPendingStatus() == com.campushub.campusbackend.domain.user.enums.UserStatus.BANNED) {
                int activeCount = orderRepository.countActiveByPartyId(userId);
                if (activeCount == 0) {
                    user.setStatus(com.campushub.campusbackend.domain.user.enums.UserStatus.BANNED);
                    user.setPendingStatus(null);
                    userRepository.save(user);
                }
            }
        });
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_MISSING);
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private Long requireDemandId(Long demandId) {
        if (demandId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "demandId 不能为空");
        }
        return demandId;
    }

    private DemandContent requireOpenDemand(Long demandId) {
        DemandContent demand = contentRepository.findDemandById(demandId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        if (demand.getDemandStatus() != DemandStatus.OPEN) {
            throw new BusinessException(ErrorCode.DEMEND_CLOSED);
        }
        return demand;
    }

    private Map<Long, DemandContent> buildDemandMap(List<Order> orders) {
        List<Long> demandIds = orders.stream()
            .map(Order::getDemandId)
            .distinct()
            .toList();
        if (demandIds.isEmpty()) {
            return Map.of();
        }
        return contentRepository.findAllDemandsByIds(demandIds).stream()
            .collect(Collectors.toMap(DemandContent::getContentId, Function.identity()));
    }

    private Map<Long, String> buildUserNameMap(List<Order> orders) {
        Set<Long> userIds = new HashSet<>();
        for (Order order : orders) {
            if (order.getClientId() != null) {
                userIds.add(order.getClientId());
            }
            if (order.getProviderId() != null) {
                userIds.add(order.getProviderId());
            }
        }
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findAllByIds(new ArrayList<>(userIds)).stream()
            .collect(Collectors.toMap(User::getUserId, User::getNickname));
    }

    private Boolean parseRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        return switch (role.trim().toLowerCase()) {
            case "publisher" -> true;
            case "taker" -> false;
            default -> null;
        };
    }

    private String resolveUserName(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId).map(User::getNickname).orElse(null);
    }
}
