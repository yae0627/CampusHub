package com.campushub.campusbackend.application.notification.service;

import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;

/**
 * 通知事件应用服务接口。
 * 负责将领域事件转换为系统通知并持久化。
 */
public interface NotificationEventService {

    /** 订单创建 → 通知双方。 */
    void notifyOrderCreated(Long orderId, Long demandId, Long clientId, Long providerId);

    /** 订单进入待评价 → 通知双方互评。 */
    void notifyOrderPendingReview(Long orderId, Long clientId, Long providerId);

    /** 订单已取消 → 通知双方。 */
    void notifyOrderCanceled(Long orderId, Long demandId, Long clientId, Long providerId);

    /** 订单已完成 → 通知双方。 */
    void notifyOrderCompleted(Long orderId, Long clientId, Long providerId);

    /** 单方确认完成 → 提醒对方确认。 */
    void notifyOrderCompleteConfirmed(Long orderId, Long demandId, Long operatorId, Long targetUserId);

    /** 单方申请取消 → 提醒对方确认。 */
    void notifyOrderCancelRequested(Long orderId, Long demandId, Long operatorId, Long targetUserId);

    /** 撤销确认完成 → 通知对方。 */
    void notifyOrderCompleteRevoked(Long orderId, Long demandId, Long operatorId, Long targetUserId);

    /** 撤销取消申请 → 通知对方。 */
    void notifyOrderCancelRequestRevoked(Long orderId, Long demandId, Long operatorId, Long targetUserId);

    /** 单方评价 → 提醒对方评价。 */
    void notifyReviewCreated(Long reviewId, Long orderId, Long fromUserId, Long toUserId);

    /** 信用分变动 → 通知用户。 */
    void notifyCreditChanged(Long userId, Double delta, CreditChangeType reason, Double newScore, Long relatedId);

    /** 信用等级变更 → 通知用户。 */
    void notifyCreditLevelChanged(Long userId, CreditLevel oldLevel, CreditLevel newLevel);

    /** 纠纷发起 → 通知投诉双方。 */
    void notifyDisputeCreated(Long disputeId, Long orderId, Long complainantId, Long respondentId);

    /** 纠纷裁定 → 通知投诉双方。 */
    void notifyDisputeCompleted(Long disputeId, Long orderId, Long complainantId, Long respondentId,
                                 String resolution, String decision);

    /** 举报裁定 → 通知举报人和被举报人。 */
    void notifyReportAdjudicated(Long reportId, Long reporterId, Long targetUserId, String decision);

    /** 评价截止提醒 → 提醒用户尽快评价，超时将自动截止并信用惩罚。 */
    void notifyOrderReviewReminder(Long orderId, Long userId, java.time.LocalDateTime deadline);

    /** 评价过期自动截止 → 通知双方截止结果和信用变化。 */
    void notifyOrderReviewExpired(Long orderId, Long nonReviewerId, Long reviewerId);

    /** 订单对端用户账户受限 → 通知当前用户关注订单进展。 */
    void notifyOrderCounterpartyRestricted(Long orderId, Long counterpartyId, Long restrictedUserId);

    /** 需求因用户账户受限被自动取消 → 通知需求发布者。 */
    void notifyDemandAutoCanceled(Long demandId, String demandTitle, Long userId);
}
