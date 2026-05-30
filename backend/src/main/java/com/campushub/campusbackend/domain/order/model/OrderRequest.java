package com.campushub.campusbackend.domain.order.model;

import com.campushub.campusbackend.domain.order.enums.OrderRequestStatus;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 接单请求领域实体。
 * <p>
 * 协助方（provider）向需求方（client）发起接单申请，
 * 需求方可以同意或拒绝，协助方可以在被处理前撤回。
 * <p>
 * 约束：
 * <ul>
 *   <li>仅 PENDING 状态可被处理（同意/拒绝/撤回）</li>
 *   <li>clientId 必须等于对应 DemandContent 的 authorId（跨聚合，由应用层保证）</li>
 *   <li>providerId 不能与 clientId 相同</li>
 *   <li>请求被同意后应由应用层创建 Order 并推进需求状态</li>
 * </ul>
 */
public class OrderRequest {
    private Long requestId;
    private Long demandId;
    private Long clientId;
    private Long providerId;
    private String requestMessage;
    private OrderRequestStatus status;
    private LocalDateTime createdDate;
    private LocalDateTime actedDate;
    private Long version;

    /**
     * 创建默认接单请求实例，初始状态为 PENDING。
     */
    public OrderRequest() {
        this.status = OrderRequestStatus.PENDING;
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 发起接单请求。
     *
     * @param demandId 需求ID，不能为空
     * @param clientId 需求方用户ID，不能为空
     * @param providerId 协助方用户ID，不能为空且不能与 clientId 相同
     * @param requestMessage 接单申请留言，可为空
     * @return 新创建的接单请求
     */
    public static OrderRequest createRequest(Long demandId, Long clientId, Long providerId, String requestMessage) {
        OrderRequest request = new OrderRequest();
        request.setDemandId(demandId);
        request.setClientId(clientId);
        request.setProviderId(providerId);
        request.setRequestMessage(requestMessage);
        return request;
    }

    /**
     * 需求方同意请求。
     *
     * @throws IllegalStateException 如果当前状态不是 PENDING
     */
    public void approve() {
        ensurePending();
        this.status = OrderRequestStatus.APPROVED;
        this.actedDate = LocalDateTime.now();
    }

    /**
     * 需求方拒绝请求。
     *
     * @throws IllegalStateException 如果当前状态不是 PENDING
     */
    public void reject() {
        ensurePending();
        this.status = OrderRequestStatus.REJECTED;
        this.actedDate = LocalDateTime.now();
    }

    /**
     * 协助方撤回请求。
     *
     * @throws IllegalStateException 如果当前状态不是 PENDING
     */
    public void cancel() {
        ensurePending();
        this.status = OrderRequestStatus.CANCELED;
        this.actedDate = LocalDateTime.now();
    }

    /**
     * 判断是否为待处理状态。
     *
     * @return true 如果状态为 PENDING
     */
    public boolean isPending() {
        return this.status == OrderRequestStatus.PENDING;
    }

    /**
     * 判断指定操作者是否有权限处理该请求。
     * <p>
     * 需求方可同意/拒绝，协助方可撤回。具体执行哪种操作由调用方根据业务上下文决定。
     *
     * @param operatorId 操作者用户ID
     * @return true 如果操作者是需求方或协助方且请求为 PENDING 状态
     */
    public boolean canBeActedBy(Long operatorId) {
        if (!isPending()) {
            return false;
        }
        return Objects.equals(operatorId, clientId) || Objects.equals(operatorId, providerId);
    }

    private void ensurePending() {
        if (!isPending()) {
            throw new IllegalStateException(
                "只有待处理(PENDING)状态的请求才能执行此操作，当前状态：" + this.status);
        }
    }

    // Getters and Setters

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public Long getDemandId() {
        return demandId;
    }

    public void setDemandId(Long demandId) {
        this.demandId = Objects.requireNonNull(demandId, "demandId cannot be null");
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = Objects.requireNonNull(clientId, "clientId cannot be null");
    }

    public Long getProviderId() {
        return providerId;
    }

    public void setProviderId(Long providerId) {
        Objects.requireNonNull(providerId, "providerId cannot be null");
        if (this.clientId != null && Objects.equals(providerId, this.clientId)) {
            throw new IllegalArgumentException("providerId 不能与 clientId 相同");
        }
        this.providerId = providerId;
    }

    public String getRequestMessage() {
        return requestMessage;
    }

    public void setRequestMessage(String requestMessage) {
        this.requestMessage = requestMessage;
    }

    public OrderRequestStatus getStatus() {
        return status;
    }

    public void setStatus(OrderRequestStatus status) {
        this.status = status == null ? OrderRequestStatus.PENDING : status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public LocalDateTime getActedDate() {
        return actedDate;
    }

    public void setActedDate(LocalDateTime actedDate) {
        this.actedDate = actedDate;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
