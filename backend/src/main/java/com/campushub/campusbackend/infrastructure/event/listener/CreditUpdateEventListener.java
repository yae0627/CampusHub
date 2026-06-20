package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.comment.repository.CommentRepository;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.dispute.event.DisputeCompletedEvent;
import com.campushub.campusbackend.domain.order.event.OrderCompletedEvent;
import com.campushub.campusbackend.domain.order.event.OrderReviewExpiredEvent;
import com.campushub.campusbackend.domain.report.event.ReportAdjudicateEvent;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.review.repository.ReviewRepository;
import com.campushub.campusbackend.application.credit.service.CreditUpdateApplicationService;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 信用积分事件监听器。
 * 
 * 统一处理与信用分相关的所有领域事件：
 * 1. OrderCompletedEvent - 订单完成，根据双方评价更新信用分
 * 2. ReportAdjudicateEvent - 举报裁定，被举报方扣分，举报人奖励分
 */
@Component
public class CreditUpdateEventListener {
    
    private static final Logger logger = LoggerFactory.getLogger(CreditUpdateEventListener.class);
    
    private final ReviewRepository reviewRepository;
    private final CommentRepository commentRepository;
    private final ContentRepository contentRepository;
    private final CreditUpdateApplicationService creditUpdateService;
    
    public CreditUpdateEventListener(ReviewRepository reviewRepository, CommentRepository commentRepository, ContentRepository contentRepository, CreditUpdateApplicationService creditUpdateService) {
        this.reviewRepository = reviewRepository;
        this.commentRepository = commentRepository;
        this.contentRepository = contentRepository;
        this.creditUpdateService = creditUpdateService;
    }
    
    /**
     * 处理订单完成事件。
     * 获取双方的评价，计算信用变化，并更新信用积分。
     */
    @EventListener
    public void onOrderCompleted(OrderCompletedEvent event) {
        try {
            logger.info("处理 OrderCompletedEvent: 订单ID={}, 需求方={}, 协助方={}", 
                event.getOrderId(), event.getClientId(), event.getProviderId());
            
            // 获取订单的所有活跃评价（仅 ACTIVE 状态）
            // 确保互评状态一致，防止已删除的评价被计入信用计分
            List<Review> reviews = reviewRepository.findActiveByOrderId(event.getOrderId());
            
            if (reviews.size() < 2) {
                logger.warn("订单活跃评价数不足: 订单ID={}, 活跃评价数={}", 
                    event.getOrderId(), reviews.size());
                return;
            }
            
            // 分别提取需求方和协助方收到的评价
            BigDecimal clientScore = BigDecimal.ZERO;  // 需求方收到的评分
            BigDecimal providerScore = BigDecimal.ZERO;  // 协助方收到的评分
            
            for (Review review : reviews) {
                if (review.getToUserId().equals(event.getClientId())) {
                    clientScore = review.getRating();
                    logger.debug("需求方收到的评分: {}", clientScore);
                } else if (review.getToUserId().equals(event.getProviderId())) {
                    providerScore = review.getRating();
                    logger.debug("协助方收到的评分: {}", providerScore);
                }
            }
            
            // 在新事务中更新信用积分
            doUpdateCredits(event.getClientId(), event.getProviderId(), 
                        clientScore, providerScore, event.getOrderId());
            
            logger.info("信用积分更新完成: 订单ID={}", event.getOrderId());
            
        } catch (Exception e) {
            logger.error("处理 OrderCompletedEvent 失败: 订单ID={}", 
                event.getOrderId(), e);
            // 记录错误但不抛出异常，避免影响订单完成流程
        }
    }

    /**
     * 处理评价过期事件。
     * 对未评价方进行信用惩罚，对已评价方进行基础分补偿。
     */
    @EventListener
    public void onOrderReviewExpired(OrderReviewExpiredEvent event) {
        try {
            logger.info("处理 OrderReviewExpiredEvent: 订单ID={}, 未评价方={}, 已评价方={}",
                event.getOrderId(), event.getNonReviewerId(), event.getReviewerId());

            creditUpdateService.updateCreditByReviewExpiry(
                event.getNonReviewerId(), event.getReviewerId(), event.getOrderId());

            logger.info("评价过期信用处理完成: 订单ID={}", event.getOrderId());
        } catch (Exception e) {
            logger.error("处理 OrderReviewExpiredEvent 失败: 订单ID={}",
                event.getOrderId(), e);
        }
    }

    /**
     * 处理纠纷裁定事件。
     * 根据裁定结果调用应用服务更新信用积分。
     */
    @EventListener
    public void onDisputeCompleted(DisputeCompletedEvent event) {
        try {
            logger.info("处理 DisputeCompletedEvent: 纠纷ID={}, 订单ID={}, 投诉人ID={}, 被投诉人ID={}, 裁定结果={}, 免信用影响={}",
                event.getDisputeId(), event.getOrderId(), event.getComplainantId(),
                event.getRespondentId(), event.getDecision(), event.isNoCreditImpact());

            if (event.isNoCreditImpact()) {
                logger.info("纠纷和解/撤回，跳过信用分操作: 纠纷ID={}", event.getDisputeId());
                return;
            }

            creditUpdateService.updateCreditByDispute(event.getComplainantId(),
                event.getRespondentId(),
                event.getSupportingCount(),
                event.getOpposingCount(),
                event.getDecision());

            logger.info("纠纷裁定信用更新完成: 纠纷ID={}", event.getDisputeId());

        } catch (Exception e) {
            logger.error("处理 DisputeCompletedEvent 失败: 纠纷ID={}",
                event.getDisputeId(), e);
        }
    }

    /**
     * 处理举报裁定事件。
     * 根据裁定结果调用应用服务更新信用积分。
     */
    @EventListener
    public void onReportAdjudicated(ReportAdjudicateEvent event) {
        try {
            logger.info("处理 ReportAdjudicateEvent: 举报ID={}, 举报人ID={}, 裁定结果={}, 目标类型={}, 目标ID={}", 
                event.getReportId(), event.getReporterId(), event.getDecision(), 
                event.getTargetType(), event.getTargetId());

            Long reporterId = event.getReporterId();
            Long targetUserId = null; // 被举报用户ID，需根据目标类型查询获取

            ReportTargetType targetType = event.getTargetType();
            Long targetId = event.getTargetId();
            if(targetType == ReportTargetType.USER){
                targetUserId = targetId;
            }else if(targetType == ReportTargetType.CONTENT){
                ContentType contentType = contentRepository.findContentTypeById(targetId)
                .orElse(null);

                if(contentType == ContentType.DEMAND){
                    targetUserId = contentRepository.findDemandById(targetId)
                        .map(d -> d.getAuthorId())
                        .orElse(null);
                }else if(contentType == ContentType.INFORMATION){
                    targetUserId = contentRepository.findInformationById(targetId)
                        .map(i -> i.getAuthorId())
                        .orElse(null);
                } else {
                    logger.warn("未知的被举报内容类型: 内容ID={}, 内容类型={}", targetId, contentType);
                    return;
                }

                if(targetUserId == null){
                    logger.warn("未找到被举报内容的作者: 内容ID={}", targetId);
                    return;
                }
            } else if (targetType == ReportTargetType.COMMENT) {
                targetUserId = commentRepository.findById(targetId)
                    .map(c -> c.getAuthorId())
                    .orElse(null);
                if (targetUserId == null) {
                    logger.warn("未找到被举报评论的作者: 评论ID={}", targetId);
                    return;
                }
            }else{
                logger.warn("未知的举报目标类型: 举报ID={}, 目标类型={}", event.getReportId(), targetType);
                return;
            }
            
            // 调用应用服务更新信用积分
            creditUpdateService.updateCreditByReportAdjudication(reporterId, targetUserId, event.getDecision());
            
            logger.info("举报裁定信用更新完成: 举报ID={}", event.getReportId());
            
        } catch (Exception e) {
            logger.error("处理 ReportAdjudicateEvent 失败: 举报ID={}", 
                event.getReportId(), e);
            // 记录错误但不抛出异常，避免影响举报裁定流程
        }
    }
    
    /**
     * 根据双方评分更新信用积分。
     * <p>
     * 在独立事务中执行信用更新，如果更新失败不会影响订单状态已变为 COMPLETED 的事实。
     *
     * @param clientId 需求方ID
     * @param providerId 协助方ID
     * @param clientScore 需求方收到的评分
     * @param providerScore 协助方收到的评分
     */
    @Transactional
    public void doUpdateCredits(Long clientId, Long providerId,
                               BigDecimal clientScore, BigDecimal providerScore, Long relatedOrderId) {
        logger.debug("开始更新信用积分 - 需求方: {}({} 分), 协助方: {}({} 分)", 
            clientId, clientScore, providerId, providerScore);
        
        // 调用应用服务进行实际的信用更新
        creditUpdateService.updateCreditByReviews(clientId, providerId, clientScore, providerScore, relatedOrderId);
        
        logger.info("信用更新成功 - 需求方: {}, 协助方: {}", clientId, providerId);
    }
}