package com.campushub.campusbackend.domain.order.model;

import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 订单领域实体。
 * <p>
 * 订单由需求方和协助方共同参与，采用双方确认机制：
 * <ul>
 *   <li>完成确认：任一方调用 {@link #confirmComplete(Long)} 标记己方完成，
 *       双方都确认后状态变为 COMPLETED</li>
 *   <li>取消确认：任一方调用 {@link #confirmCancel(Long)} 标记己方取消，
 *       双方都确认后状态变为 CANCELED</li>
 * </ul>
 * <p>
 * 确认标记使用位标志：
 * <ul>
 *   <li>bit 0（值 1）：需求方（clientId）已确认</li>
 *   <li>bit 1（值 2）：协助方（providerId）已确认</li>
 *   <li>值 3（1|2）：双方均已确认</li>
 * </ul>
 * <p>
 * 类关系：
 * <ul>
 *   <li>DemandContent 1 --- 0..1 Order（一个需求最多生成一个有效订单）</li>
 *   <li>User 1 --- * Order（一个用户可以有多个订单）</li>
 *   <li>Order 1 --- * Review（一个订单有双方评价）</li>
 * </ul>
 */
public class Order {
    /** 需求方确认标记位：bit 0 */
    private static final int COMPLETE_CLIENT = 1;
    /** 协助方确认标记位：bit 1 */
    private static final int COMPLETE_PROVIDER = 2;
    /** 双方均已确认 */
    private static final int COMPLETE_BOTH = COMPLETE_CLIENT | COMPLETE_PROVIDER;

    /** 需求方取消标记位：bit 0 */
    private static final int CANCEL_CLIENT = 1;
    /** 协助方取消标记位：bit 1 */
    private static final int CANCEL_PROVIDER = 2;
    /** 双方均已申请取消 */
    private static final int CANCEL_BOTH = CANCEL_CLIENT | CANCEL_PROVIDER;

    /** 订单待评价标记位：bit 0 */
    private static final int PENDING_REVIEW_CLIENT = 1;
    /** 订单待评价标记位：bit 1 */
    private static final int PENDING_REVIEW_PROVIDER = 2;
    /** 双方均已评价 */
    private static final int PENDING_REVIEW_BOTH = PENDING_REVIEW_CLIENT | PENDING_REVIEW_PROVIDER;

    private Long orderId;
    private Long demandId;
    private Long clientId;
    private Long providerId;
    private BigDecimal reward;
    private OrderStatus status;
    private int completeFlag;
    private int cancelFlag;
    private int pendingReviewFlag;
    private LocalDateTime createdDate;
    private LocalDateTime acceptedDate;
    private LocalDateTime completedDate;
    private LocalDateTime pendingReviewDate;
    private LocalDateTime canceledDate;
    private Long version;

    /**
     * 创建默认订单实例，初始状态为 IN_PROGRESS，确认标记均为 0。
     */
    public Order() {
        this.status = OrderStatus.IN_PROGRESS;
        this.completeFlag = 0;
        this.cancelFlag = 0;
        this.pendingReviewFlag = 0;
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 创建订单。
     *
     * @param demandId 需求ID，不能为空
     * @param clientId 发布需求的用户ID，不能为空
     * @param reward 订单报酬，可为空
     * @return 新创建的订单
     */
    public static Order createOrder(Long demandId, Long clientId, BigDecimal reward) {
        Order order = new Order();
        order.setDemandId(demandId);
        order.setClientId(clientId);
        order.setReward(reward);
        return order;
    }

    /**
     * 设置接单方，仅在尚无接单方时可调用。
     *
     * @param providerId 接单用户ID，不能为空且不能与 clientId 相同
     * @throws IllegalStateException 如果已有接单方
     */
    public void acceptOrder(Long providerId) {
        if (this.providerId != null) {
            throw new IllegalStateException("订单已有接单方，不可重复接单");
        }
        Objects.requireNonNull(providerId, "providerId cannot be null");
        if (Objects.equals(providerId, this.clientId)) {
            throw new IllegalArgumentException("接单方不能与发布方为同一用户");
        }
        this.providerId = providerId;
        this.acceptedDate = LocalDateTime.now();
    }

    /**
     * 确认完成（由需求方或协助方调用）。
     * <p>
     * 设置己方完成标记位。当双方都已确认完成时，订单状态自动变为 PENDING_REVIEW。
     *
     * @param operatorId 操作者用户ID
     * @throws IllegalStateException 如果当前状态不是 IN_PROGRESS
     * @throws IllegalArgumentException 如果操作者不是订单参与方
     */
    public void confirmComplete(Long operatorId) {
        if (this.status != OrderStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                "只有进行中(IN_PROGRESS)的订单才能确认完成，当前状态：" + this.status);
        }
        if (Objects.equals(operatorId, this.clientId)) {
            this.completeFlag |= COMPLETE_CLIENT;
        } else if (Objects.equals(operatorId, this.providerId)) {
            this.completeFlag |= COMPLETE_PROVIDER;
        } else {
            throw new IllegalArgumentException("只有订单参与方才能确认完成");
        }

        if (this.completeFlag == COMPLETE_BOTH) {
            this.status = OrderStatus.PENDING_REVIEW;
            this.completedDate = LocalDateTime.now();
            this.pendingReviewDate = LocalDateTime.now();
        }
    }

    /**
     * 双方互评（由需求方或协助方调用）。
     * <p>
     * 设置己方待评价标记位。当双方都已评价时，订单状态自动变为 COMPLETED。
     * @param operatorId
     * @throws IllegalStateException 如果当前状态不是 PENDING_REVIEW
     * @throws IllegalArgumentException 如果操作者不是订单参与方
     */
    public void confirmReview(Long operatorId) {
        if (this.status != OrderStatus.PENDING_REVIEW) {
            throw new IllegalStateException(
                "只有待评价(PENDING_REVIEW)的订单才能确认评价，当前状态：" + this.status);
        }
        if (Objects.equals(operatorId, this.clientId)) {
            this.pendingReviewFlag |= PENDING_REVIEW_CLIENT;
        } else if (Objects.equals(operatorId, this.providerId)) {
            this.pendingReviewFlag |= PENDING_REVIEW_PROVIDER;
        } else {
            throw new IllegalArgumentException("只有订单参与方才能确认评价");
        }

        if (this.pendingReviewFlag == PENDING_REVIEW_BOTH) {
            this.status = OrderStatus.COMPLETED;
        }
    }

    /**
     * 申请取消（由需求方或协助方调用）。
     * <p>
     * 设置己方取消标记位。当双方都申请取消时，订单状态自动变为 CANCELED。
     *
     * @param operatorId 操作者用户ID
     * @throws IllegalStateException 如果当前状态不允许取消
     * @throws IllegalArgumentException 如果操作者不是订单参与方
     */
    public void confirmCancel(Long operatorId) {
        if (!canCancel()) {
            throw new IllegalStateException(
                "订单当前状态不允许取消，当前状态：" + this.status);
        }
        if (Objects.equals(operatorId, this.clientId)) {
            this.cancelFlag |= CANCEL_CLIENT;
        } else if (Objects.equals(operatorId, this.providerId)) {
            this.cancelFlag |= CANCEL_PROVIDER;
        } else {
            throw new IllegalArgumentException("只有订单参与方才能申请取消");
        }

        if (this.cancelFlag == CANCEL_BOTH) {
            this.status = OrderStatus.CANCELED;
            this.canceledDate = LocalDateTime.now();
        }
    }

    /**
     * 撤销己方完成确认。
     * @param operatorId 操作者用户ID
     */
    public void revokeComplete(Long operatorId) {
        if (this.status != OrderStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                "只有进行中(IN_PROGRESS)的订单才能撤销完成确认，当前状态：" + this.status);
        }
        if (Objects.equals(operatorId, this.clientId)) {
            if ((this.completeFlag & COMPLETE_CLIENT) == 0) return;
            this.completeFlag &= ~COMPLETE_CLIENT;
        } else if (Objects.equals(operatorId, this.providerId)) {
            if ((this.completeFlag & COMPLETE_PROVIDER) == 0) return;
            this.completeFlag &= ~COMPLETE_PROVIDER;
        } else {
            throw new IllegalArgumentException("只有订单参与方才能撤销完成确认");
        }
    }

    /**
     * 撤销己方取消申请。
     * @param operatorId 操作者用户ID
     */
    public void revokeCancel(Long operatorId) {
        if (this.status != OrderStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                "只有进行中(IN_PROGRESS)的订单才能撤销取消申请，当前状态：" + this.status);
        }
        if (Objects.equals(operatorId, this.clientId)) {
            if ((this.cancelFlag & CANCEL_CLIENT) == 0) return;
            this.cancelFlag &= ~CANCEL_CLIENT;
        } else if (Objects.equals(operatorId, this.providerId)) {
            if ((this.cancelFlag & CANCEL_PROVIDER) == 0) return;
            this.cancelFlag &= ~CANCEL_PROVIDER;
        } else {
            throw new IllegalArgumentException("只有订单参与方才能撤销取消申请");
        }
    }

    /**
     * 判断订单是否可以被接单。
     *
     * @return true 如果尚无接单方
     */
    public boolean canAccept() {
        return this.providerId == null;
    }

    /**
     * 判断订单是否可以进行完成确认。
     *
     * @return true 如果状态为 IN_PROGRESS
     */
    public boolean canComplete() {
        return this.status == OrderStatus.IN_PROGRESS;
    }

    /**
     * 判断订单是否可以被取消。
     *
     * @return true 如果状态为 IN_PROGRESS
     */
    public boolean canCancel() {
        return this.status == OrderStatus.IN_PROGRESS;
    }

    /**
     * 评价过期自动截止，强制将订单标记为已完成。
     *
     * @throws IllegalStateException 如果当前状态不是 PENDING_REVIEW
     */
    public void expireReview() {
        if (this.status != OrderStatus.PENDING_REVIEW) {
            throw new IllegalStateException(
                "只有待评价(PENDING_REVIEW)的订单才能过期截止，当前状态：" + this.status);
        }
        this.status = OrderStatus.COMPLETED;
    }

    /**
     * 进入纠纷状态。任意非纠纷状态均可发起纠纷。
     *
     * @throws IllegalStateException 如果当前状态已是 IN_DISPUTE
     */
    public void markDisputed() {
        if (this.status == OrderStatus.IN_DISPUTE) {
            throw new IllegalStateException(
                "订单已在纠纷中(IN_DISPUTE)，不可重复进入纠纷");
        }
        this.status = OrderStatus.IN_DISPUTE;
    }

    /**
     * 判断指定用户是否为订单参与方。
     *
     * @param userId 用户ID
     * @return true 如果用户是需求方或协助方
     */
    public boolean isOrderParty(Long userId) {
        return Objects.equals(userId, this.clientId) || Objects.equals(userId, this.providerId);
    }

    /**
     * 判断当前用户是否已确认完成。
     *
     * @param operatorId 用户ID
     * @return true 如果该用户已标记完成
     */
    public boolean hasConfirmedComplete(Long operatorId) {
        if (Objects.equals(operatorId, this.clientId)) {
            return (this.completeFlag & COMPLETE_CLIENT) != 0;
        }
        if (Objects.equals(operatorId, this.providerId)) {
            return (this.completeFlag & COMPLETE_PROVIDER) != 0;
        }
        return false;
    }

    /**
     * 判断当前用户是否已申请取消。
     *
     * @param operatorId 用户ID
     * @return true 如果该用户已标记取消
     */
    public boolean hasConfirmedCancel(Long operatorId) {
        if (Objects.equals(operatorId, this.clientId)) {
            return (this.cancelFlag & CANCEL_CLIENT) != 0;
        }
        if (Objects.equals(operatorId, this.providerId)) {
            return (this.cancelFlag & CANCEL_PROVIDER) != 0;
        }
        return false;
    }

    // Getters and Setters

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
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
        this.providerId = providerId;
    }

    public BigDecimal getReward() {
        return reward;
    }

    public void setReward(BigDecimal reward) {
        this.reward = reward;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status == null ? OrderStatus.IN_PROGRESS : status;
    }

    public int getCompleteFlag() {
        return completeFlag;
    }

    public void setCompleteFlag(int completeFlag) {
        if (completeFlag < 0 || completeFlag > 3) {
            throw new IllegalArgumentException("completeFlag 必须在 0~3 之间");
        }
        this.completeFlag = completeFlag;
    }

    public int getCancelFlag() {
        return cancelFlag;
    }

    public void setCancelFlag(int cancelFlag) {
        if (cancelFlag < 0 || cancelFlag > 3) {
            throw new IllegalArgumentException("cancelFlag 必须在 0~3 之间");
        }
        this.cancelFlag = cancelFlag;
    }

    public int getPendingReviewFlag() {
        return pendingReviewFlag;
    }

    public void setPendingReviewFlag(int pendingReviewFlag) {
        if (pendingReviewFlag < 0 || pendingReviewFlag > 3) {
            throw new IllegalArgumentException("pendingReviewFlag 必须在 0~3 之间");
        }
        this.pendingReviewFlag = pendingReviewFlag;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public LocalDateTime getAcceptedDate() {
        return acceptedDate;
    }

    public void setAcceptedDate(LocalDateTime acceptedDate) {
        this.acceptedDate = acceptedDate;
    }

    public LocalDateTime getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDateTime completedDate) {
        this.completedDate = completedDate;
    }

    public LocalDateTime getPendingReviewDate() {
        return pendingReviewDate;
    }

    public void setPendingReviewDate(LocalDateTime pendingReviewDate) {
        this.pendingReviewDate = pendingReviewDate;
    }

    public LocalDateTime getCanceledDate() {
        return canceledDate;
    }

    public void setCanceledDate(LocalDateTime canceledDate) {
        this.canceledDate = canceledDate;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
