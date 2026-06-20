package com.campushub.campusbackend.application.notification.impl;

import com.campushub.campusbackend.application.notification.dto.response.NotificationResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.application.notification.service.NotificationEventService;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;
import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;
import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 通知事件应用服务实现。
 */
@Service
public class NotificationEventServiceImpl implements NotificationEventService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationEventServiceImpl.class);

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationEventServiceImpl(NotificationRepository notificationRepository,
                                         SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    @Transactional
    public void notifyOrderCreated(Long orderId, Long demandId, Long clientId, Long providerId) {
        // 通知发布方
        saveNotification(clientId, MessageType.ORDER_NOTIFICATION,
            "订单创建成功",
            "您的需求已被接单，订单编号：" + orderId,
            orderId);

        // 通知接单方
        saveNotification(providerId, MessageType.ORDER_NOTIFICATION,
            "接单成功",
            "您已成功接单，订单编号：" + orderId,
            orderId);

        logger.info("订单创建通知已发送: orderId={}, clientId={}, providerId={}", orderId, clientId, providerId);
    }

    @Override
    @Transactional
    public void notifyOrderPendingReview(Long orderId, Long clientId, Long providerId) {
        String content = "订单双方已确认完成，请尽快对对方进行评价，订单编号：" + orderId;

        saveNotification(clientId, MessageType.ORDER_NOTIFICATION, "订单待评价", content, orderId);
        saveNotification(providerId, MessageType.ORDER_NOTIFICATION, "订单待评价", content, orderId);

        logger.info("订单待评价通知已发送: orderId={}", orderId);
    }

    @Override
    @Transactional
    public void notifyOrderCanceled(Long orderId, Long demandId, Long clientId, Long providerId) {
        String content = "订单已被取消，订单编号：" + orderId;

        saveNotification(clientId, MessageType.ORDER_NOTIFICATION, "订单已取消", content, orderId);
        saveNotification(providerId, MessageType.ORDER_NOTIFICATION, "订单已取消", content, orderId);

        logger.info("订单取消通知已发送: orderId={}", orderId);
    }

    @Override
    @Transactional
    public void notifyOrderCompleted(Long orderId, Long clientId, Long providerId) {
        String content = "订单已完成，感谢您的参与，订单编号：" + orderId;

        saveNotification(clientId, MessageType.ORDER_NOTIFICATION, "订单已完成", content, orderId);
        saveNotification(providerId, MessageType.ORDER_NOTIFICATION, "订单已完成", content, orderId);

        logger.info("订单完成通知已发送: orderId={}", orderId);
    }

    @Override
    @Transactional
    public void notifyOrderCompleteConfirmed(Long orderId, Long demandId, Long operatorId, Long targetUserId) {
        saveNotification(targetUserId, MessageType.ORDER_NOTIFICATION,
            "对方已确认完成",
            "对方已确认完成订单，请尽快确认以进入评价阶段，订单编号：" + orderId,
            orderId);

        logger.info("单方确认完成通知已发送: orderId={}, targetUserId={}", orderId, targetUserId);
    }

    @Override
    @Transactional
    public void notifyOrderCancelRequested(Long orderId, Long demandId, Long operatorId, Long targetUserId) {
        saveNotification(targetUserId, MessageType.ORDER_NOTIFICATION,
            "对方申请取消订单",
            "对方申请取消订单，需要你确认取消，订单编号：" + orderId,
            orderId);

        logger.info("单方取消申请通知已发送: orderId={}, targetUserId={}", orderId, targetUserId);
    }

    @Override
    @Transactional
    public void notifyOrderCompleteRevoked(Long orderId, Long demandId, Long operatorId, Long targetUserId) {
        saveNotification(targetUserId, MessageType.ORDER_NOTIFICATION,
            "对方撤销了完成确认",
            "对方撤销了完成确认，订单编号：" + orderId,
            orderId);
        logger.info("撤销完成确认通知已发送: orderId={}, targetUserId={}", orderId, targetUserId);
    }

    @Override
    @Transactional
    public void notifyOrderCancelRequestRevoked(Long orderId, Long demandId, Long operatorId, Long targetUserId) {
        saveNotification(targetUserId, MessageType.ORDER_NOTIFICATION,
            "对方撤销了取消申请",
            "对方撤销了取消申请，订单编号：" + orderId,
            orderId);
        logger.info("撤销取消申请通知已发送: orderId={}, targetUserId={}", orderId, targetUserId);
    }

    @Override
    @Transactional
    public void notifyReviewCreated(Long reviewId, Long orderId, Long fromUserId, Long toUserId) {
        saveNotification(toUserId, MessageType.ORDER_NOTIFICATION,
            "收到新评价",
            "您收到了一条新评价，请尽快也对对方进行评价，订单编号：" + orderId,
            orderId);

        logger.info("评价提醒通知已发送: orderId={}, toUserId={}", orderId, toUserId);
    }

    @Override
    @Transactional
    public void notifyCreditChanged(Long userId, Double delta, CreditChangeType reason,
                                     Double newScore, Long relatedId) {
        String direction = delta >= 0 ? "增加" : "减少";
        saveNotification(userId, MessageType.CREDIT_NOTIFICATION,
            "信用分变动",
            String.format("您的信用分%s了 %.1f 分，当前信用分：%.1f", direction, Math.abs(delta), newScore),
            relatedId);

        logger.info("信用分变动通知已发送: userId={}, delta={}", userId, delta);
    }

    @Override
    @Transactional
    public void notifyCreditLevelChanged(Long userId, CreditLevel oldLevel, CreditLevel newLevel) {
        String content;

        //等级降低为LOW时，额外发送账户受限内容
        if(newLevel == CreditLevel.LOW){
            content = String.format("您的信用等级已降低为 %s，账户已受限，请尽快提升信用等级以恢复账户正常使用", newLevel);
        }else{
            content = String.format("您的信用等级已从 %s 变更为 %s", oldLevel, newLevel);
        }

        saveNotification(userId, MessageType.CREDIT_NOTIFICATION,
            "信用等级变更",
            content,
            null);

        logger.info("信用等级变更通知已发送: userId={}, {} -> {}", userId, oldLevel, newLevel);
    }

    @Override
    @Transactional
    public void notifyDisputeCreated(Long disputeId, Long orderId, Long complainantId, Long respondentId) {
        // 通知投诉人
        saveNotification(complainantId, MessageType.CONFLICT_NOTIFICATION,
            "纠纷已发起",
            "您已发起纠纷，纠纷编号：" + disputeId + "，等待处理",
            disputeId);

        // 通知被投诉人
        saveNotification(respondentId, MessageType.CONFLICT_NOTIFICATION,
            "您被卷入一起纠纷",
            "您被卷入一起纠纷，纠纷编号：" + disputeId + "，请关注处理进展",
            disputeId);

        logger.info("纠纷发起通知已发送: disputeId={}", disputeId);
    }

    @Override
    @Transactional
    public void notifyDisputeCompleted(Long disputeId, Long orderId, Long complainantId,
                                        Long respondentId, String resolution, String decision) {
        String title;
        String content;
        if (decision != null) {
            title = "纠纷裁定结果";
            content = "纠纷已被管理员裁定，结果：" + decision + "，纠纷编号：" + disputeId;
        } else {
            title = "纠纷已结束";
            content = (resolution != null ? resolution : "纠纷已结束") + "，纠纷编号：" + disputeId;
        }

        saveNotification(complainantId, MessageType.CONFLICT_NOTIFICATION, title, content, disputeId);
        saveNotification(respondentId, MessageType.CONFLICT_NOTIFICATION, title, content, disputeId);

        logger.info("纠纷结束通知已发送: disputeId={}, decision={}, resolution={}", disputeId, decision, resolution);
    }

    @Override
    @Transactional
    public void notifyOrderReviewExpired(Long orderId, Long nonReviewerId, Long reviewerId) {
        // 通知未评价方：评价已截止，信用已惩罚
        saveNotification(nonReviewerId, MessageType.ORDER_NOTIFICATION,
            "评价已截止",
            "订单" + orderId + "的评价已超过48小时，系统已自动截止并对您进行信用惩罚，请及时完成评价以维护信用",
            orderId);

        // 通知已评价方：评价已截止，已获得基础分补偿
        saveNotification(reviewerId, MessageType.ORDER_NOTIFICATION,
            "评价已截止",
            "订单" + orderId + "因对方未在48小时内完成评价，系统已自动截止，您已获得基础信用分补偿",
            orderId);

        logger.info("评价过期自动截止通知已发送: orderId={}, nonReviewerId={}, reviewerId={}",
            orderId, nonReviewerId, reviewerId);
    }

    @Override
    @Transactional
    public void notifyOrderReviewReminder(Long orderId, Long userId, java.time.LocalDateTime deadline) {
        java.time.Duration remaining = java.time.Duration.between(java.time.LocalDateTime.now(), deadline);
        long days = remaining.toDays();
        long hours = remaining.toHours() % 24;

        String timeStr;
        if (days > 0) {
            timeStr = days + "天" + hours + "小时";
        } else {
            timeStr = hours + "小时";
        }

        String content = "订单" + orderId + "还未评价，请尽快评价，"
            + "若在" + timeStr + "后还未评价，将自动截止，并做出信用惩罚";

        saveNotification(userId, MessageType.ORDER_NOTIFICATION,
            "评价截止提醒", content, orderId);

        logger.info("评价截止提醒通知已发送: orderId={}, userId={}", orderId, userId);
    }

    @Override
    @Transactional
    public void notifyReportAdjudicated(Long reportId, Long reporterId, Long targetUserId, String decision) {
        String resultText = "EXECUTE".equals(decision) ? "举报成立，已对被举报方进行处罚" : "举报被驳回";

        // 通知举报人
        saveNotification(reporterId, MessageType.CONFLICT_NOTIFICATION,
            "举报裁定结果",
            "您的举报已被处理，结果：" + resultText + "，举报编号：" + reportId,
            reportId);

        // 通知被举报人
        if (targetUserId != null) {
            saveNotification(targetUserId, MessageType.CONFLICT_NOTIFICATION,
                "举报裁定结果",
                "关于您的举报已被处理，结果：" + resultText + "，举报编号：" + reportId,
                reportId);
        }

        logger.info("举报裁定通知已发送: reportId={}, reporterId={}, targetUserId={}", reportId, reporterId, targetUserId);
    }

    private void saveNotification(Long recipientId, MessageType type, String title, String content, Long relatedId) {
        Notification notification = Notification.create(recipientId, type, title, content, relatedId);
        notificationRepository.save(notification);

        // 实时推送通知到 WebSocket
        pushNotification(recipientId, notification);
    }

    /** 通过 WebSocket 实时推送通知给指定用户。 */
    private void pushNotification(Long recipientId, Notification notification) {
        try {
            NotificationResponse response = toPushResponse(notification);
            messagingTemplate.convertAndSendToUser(
                recipientId.toString(),
                "/queue/notifications",
                response);

            // 同步推送最新未读数
            int unreadCount = notificationRepository.countUnreadByRecipientId(recipientId);
            messagingTemplate.convertAndSendToUser(
                recipientId.toString(),
                "/queue/unread-count",
                new UnreadCountResponse(unreadCount));
        } catch (Exception e) {
            logger.warn("WebSocket 推送失败: recipientId={}", recipientId, e);
        }
    }

    private static NotificationResponse toPushResponse(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setNotificationId(notification.getNotificationId());
        response.setType(notification.getType().name());
        response.setTitle(notification.getTitle());
        response.setContent(notification.getContent());
        response.setIsRead(notification.getIsRead());
        response.setRelatedId(notification.getRelatedId());
        response.setCreatedDate(notification.getCreatedDate());
        return response;
    }

    @Override
    public void notifyOrderCounterpartyRestricted(Long orderId, Long counterpartyId, Long restrictedUserId) {
        saveNotification(counterpartyId, MessageType.ORDER_NOTIFICATION,
            "订单关联用户账户受限",
            "您参与的订单 #" + orderId + " 的对方用户账户状态异常，订单本身不受影响可继续完成。如有疑问请联系管理员。",
            orderId);
        logger.info("订单对端受限通知已发送: orderId={}, counterpartyId={}", orderId, counterpartyId);
    }

    @Override
    public void notifyDemandAutoCanceled(Long demandId, String demandTitle, Long userId) {
        String title = "需求已被自动取消";
        String content = "由于您的账户状态异常，需求「" + (demandTitle != null ? demandTitle : "#" + demandId)
            + "」已被系统自动取消。如有疑问请联系管理员。";
        saveNotification(userId, MessageType.SYSTEM_NOTIFICATION, title, content, demandId);
        logger.info("需求自动取消通知已发送: demandId={}, userId={}", demandId, userId);
    }
}
