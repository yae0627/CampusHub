package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.application.notification.service.NotificationEventService;
import com.campushub.campusbackend.domain.comment.repository.CommentRepository;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.credit.event.CreditChangeEvent;
import com.campushub.campusbackend.domain.credit.event.CreditLevelChangeEvent;
import com.campushub.campusbackend.domain.dispute.event.DisputeCompletedEvent;
import com.campushub.campusbackend.domain.dispute.event.DisputeCreatedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCancelRequestRevokedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCancelRequestedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCanceledEvent;
import com.campushub.campusbackend.domain.order.event.OrderCompleteConfirmedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCompleteRevokedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCompletedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCreatedEvent;
import com.campushub.campusbackend.domain.order.event.OrderPendingReviewEvent;
import com.campushub.campusbackend.domain.order.event.OrderReviewExpiredEvent;
import com.campushub.campusbackend.domain.order.event.OrderReviewReminderEvent;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import com.campushub.campusbackend.domain.report.event.ReportAdjudicateEvent;
import com.campushub.campusbackend.domain.review.event.ReviewCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 通知事件监听器。
 * 统一监听所有领域事件，将其转换为系统通知并持久化。
 */
@Component
public class NotificationListener {

    private static final Logger logger = LoggerFactory.getLogger(NotificationListener.class);

    private final NotificationEventService notificationEventService;
    private final ContentRepository contentRepository;
    private final CommentRepository commentRepository;

    public NotificationListener(NotificationEventService notificationEventService,
                                 ContentRepository contentRepository,
                                 CommentRepository commentRepository) {
        this.notificationEventService = notificationEventService;
        this.contentRepository = contentRepository;
        this.commentRepository = commentRepository;
    }

    // ==================== 订单事件 ====================

    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        try {
            logger.info("处理 OrderCreatedEvent: orderId={}, clientId={}, providerId={}",
                event.getOrderId(), event.getClientId(), event.getProviderId());
            notificationEventService.notifyOrderCreated(
                event.getOrderId(), event.getDemandId(),
                event.getClientId(), event.getProviderId());
        } catch (Exception e) {
            logger.error("处理 OrderCreatedEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderPendingReview(OrderPendingReviewEvent event) {
        try {
            logger.info("处理 OrderPendingReviewEvent: orderId={}", event.getOrderId());
            notificationEventService.notifyOrderPendingReview(
                event.getOrderId(), event.getClientId(), event.getProviderId());
        } catch (Exception e) {
            logger.error("处理 OrderPendingReviewEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderReviewReminder(OrderReviewReminderEvent event) {
        try {
            logger.info("处理 OrderReviewReminderEvent: orderId={}, userId={}",
                event.getOrderId(), event.getUserId());
            notificationEventService.notifyOrderReviewReminder(
                event.getOrderId(), event.getUserId(), event.getDeadline());
        } catch (Exception e) {
            logger.error("处理 OrderReviewReminderEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderReviewExpired(OrderReviewExpiredEvent event) {
        try {
            logger.info("处理 OrderReviewExpiredEvent: orderId={}", event.getOrderId());
            notificationEventService.notifyOrderReviewExpired(
                event.getOrderId(), event.getNonReviewerId(), event.getReviewerId());
        } catch (Exception e) {
            logger.error("处理 OrderReviewExpiredEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderCanceled(OrderCanceledEvent event) {
        try {
            logger.info("处理 OrderCanceledEvent: orderId={}", event.getOrderId());
            notificationEventService.notifyOrderCanceled(
                event.getOrderId(), event.getDemandId(), event.getClientId(), event.getProviderId());
        } catch (Exception e) {
            logger.error("处理 OrderCanceledEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderCompleted(OrderCompletedEvent event) {
        try {
            logger.info("处理 OrderCompletedEvent: orderId={}", event.getOrderId());
            notificationEventService.notifyOrderCompleted(
                event.getOrderId(), event.getClientId(), event.getProviderId());
        } catch (Exception e) {
            logger.error("处理 OrderCompletedEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderCompleteConfirmed(OrderCompleteConfirmedEvent event) {
        try {
            logger.info("处理 OrderCompleteConfirmedEvent: orderId={}, targetUserId={}",
                event.getOrderId(), event.getTargetUserId());
            notificationEventService.notifyOrderCompleteConfirmed(
                event.getOrderId(), event.getDemandId(),
                event.getOperatorId(), event.getTargetUserId());
        } catch (Exception e) {
            logger.error("处理 OrderCompleteConfirmedEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderCancelRequested(OrderCancelRequestedEvent event) {
        try {
            logger.info("处理 OrderCancelRequestedEvent: orderId={}, targetUserId={}",
                event.getOrderId(), event.getTargetUserId());
            notificationEventService.notifyOrderCancelRequested(
                event.getOrderId(), event.getDemandId(),
                event.getOperatorId(), event.getTargetUserId());
        } catch (Exception e) {
            logger.error("处理 OrderCancelRequestedEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderCompleteRevoked(OrderCompleteRevokedEvent event) {
        try {
            logger.info("处理 OrderCompleteRevokedEvent: orderId={}, targetUserId={}",
                event.getOrderId(), event.getTargetUserId());
            notificationEventService.notifyOrderCompleteRevoked(
                event.getOrderId(), event.getDemandId(),
                event.getOperatorId(), event.getTargetUserId());
        } catch (Exception e) {
            logger.error("处理 OrderCompleteRevokedEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    @EventListener
    public void onOrderCancelRequestRevoked(OrderCancelRequestRevokedEvent event) {
        try {
            logger.info("处理 OrderCancelRequestRevokedEvent: orderId={}, targetUserId={}",
                event.getOrderId(), event.getTargetUserId());
            notificationEventService.notifyOrderCancelRequestRevoked(
                event.getOrderId(), event.getDemandId(),
                event.getOperatorId(), event.getTargetUserId());
        } catch (Exception e) {
            logger.error("处理 OrderCancelRequestRevokedEvent 失败: orderId={}", event.getOrderId(), e);
        }
    }

    // ==================== 评价事件 ====================

    @EventListener
    public void onReviewCreated(ReviewCreatedEvent event) {
        try {
            logger.info("处理 ReviewCreatedEvent: reviewId={}, orderId={}, fromUserId={}",
                event.getReviewId(), event.getOrderId(), event.getFromUserId());
            notificationEventService.notifyReviewCreated(
                event.getReviewId(), event.getOrderId(),
                event.getFromUserId(), event.getToUserId());
        } catch (Exception e) {
            logger.error("处理 ReviewCreatedEvent 失败: reviewId={}", event.getReviewId(), e);
        }
    }

    // ==================== 信用事件 ====================

    @EventListener
    public void onCreditChanged(CreditChangeEvent event) {
        try {
            logger.info("处理 CreditChangeEvent: userId={}, delta={}", event.getUserId(), event.getDelta());
            notificationEventService.notifyCreditChanged(
                event.getUserId(), event.getDelta(), event.getReason(),
                event.getNewScore(), event.getRelatedId());
        } catch (Exception e) {
            logger.error("处理 CreditChangeEvent 失败: userId={}", event.getUserId(), e);
        }
    }

    @EventListener
    public void onCreditLevelChanged(CreditLevelChangeEvent event) {
        try {
            logger.info("处理 CreditLevelChangeEvent: userId={}, {} -> {}",
                event.getUserId(), event.getOldLevel(), event.getNewLevel());
            notificationEventService.notifyCreditLevelChanged(
                event.getUserId(), event.getOldLevel(), event.getNewLevel());
        } catch (Exception e) {
            logger.error("处理 CreditLevelChangeEvent 失败: userId={}", event.getUserId(), e);
        }
    }

    // ==================== 纠纷事件 ====================

    @EventListener
    public void onDisputeCreated(DisputeCreatedEvent event) {
        try {
            logger.info("处理 DisputeCreatedEvent: disputeId={}, orderId={}",
                event.getDisputeId(), event.getOrderId());
            notificationEventService.notifyDisputeCreated(
                event.getDisputeId(), event.getOrderId(),
                event.getComplainantId(), event.getRespondentId());
        } catch (Exception e) {
            logger.error("处理 DisputeCreatedEvent 失败: disputeId={}", event.getDisputeId(), e);
        }
    }

    @EventListener
    public void onDisputeCompleted(DisputeCompletedEvent event) {
        try {
            logger.info("处理 DisputeCompletedEvent: disputeId={}, decision={}",
                event.getDisputeId(), event.getDecision());
            notificationEventService.notifyDisputeCompleted(
                event.getDisputeId(), event.getOrderId(),
                event.getComplainantId(), event.getRespondentId(),
                event.getResolution(),
                event.getDecision() != null ? event.getDecision().name() : null);
        } catch (Exception e) {
            logger.error("处理 DisputeCompletedEvent 失败: disputeId={}", event.getDisputeId(), e);
        }
    }

    // ==================== 举报事件 ====================

    @EventListener
    public void onReportAdjudicated(ReportAdjudicateEvent event) {
        try {
            logger.info("处理 ReportAdjudicateEvent: reportId={}, decision={}",
                event.getReportId(), event.getDecision());

            Long targetUserId = resolveTargetUserId(event.getTargetType(), event.getTargetId());
            notificationEventService.notifyReportAdjudicated(
                event.getReportId(), event.getReporterId(), targetUserId,
                event.getDecision() != null ? event.getDecision().name() : null);
        } catch (Exception e) {
            logger.error("处理 ReportAdjudicateEvent 失败: reportId={}", event.getReportId(), e);
        }
    }

    /**
     * 根据举报目标类型解析被举报用户 ID。
     */
    private Long resolveTargetUserId(ReportTargetType targetType, Long targetId) {
        if (targetType == ReportTargetType.USER) {
            return targetId;
        }
        if (targetType == ReportTargetType.CONTENT) {
            ContentType contentType = contentRepository.findContentTypeById(targetId).orElse(null);
            if (contentType == ContentType.DEMAND) {
                return contentRepository.findDemandById(targetId)
                    .map(d -> d.getAuthorId()).orElse(null);
            }
            if (contentType == ContentType.INFORMATION) {
                return contentRepository.findInformationById(targetId)
                    .map(i -> i.getAuthorId()).orElse(null);
            }
            return null;
        }
        if (targetType == ReportTargetType.COMMENT) {
            return commentRepository.findById(targetId)
                .map(c -> c.getAuthorId()).orElse(null);
        }
        return null;
    }
}
