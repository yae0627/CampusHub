package com.campushub.campusbackend.application.credit.service;

import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;

import java.math.BigDecimal;

/**
 * 信用积分更新应用服务接口。
 * 负责处理信用积分的更新逻辑，包括根据订单评价更新信用、记录变化历史等。
 */
public interface CreditUpdateApplicationService {
    
    /**
     * 根据订单完成的双方评价更新信用积分。
     * <p>
     * 当订单进入 COMPLETED 状态时调用此方法，根据双方收到的评分计算
     * 信用变化，并为双方更新信用积分及记录变化历史。
     *
     * @param clientId 需求方用户 ID
     * @param providerId 协助方用户 ID
     * @param clientScore 需求方收到的评分
     * @param providerScore 协助方收到的评分
     */
    void updateCreditByReviews(Long clientId, Long providerId,
                              BigDecimal clientScore, BigDecimal providerScore, Long relatedOrderId);
    
    /**
     * 根据纠纷裁定更新信用积分。
     * <p>
     * 当纠纷裁定完成时调用此方法，根据裁定结果更新用户的信用积分。
     *
     * @param reporterId 投诉人用户 ID
     * @param targetUserId 被投诉人用户 ID
     * @param supportingCount 支持票数
     * @param opposingCount 反对票数
     * @param decision 裁定结果
     */
    void updateCreditByDispute(Long reporterId, Long targetUserId,
                                           int supportingCount, int opposingCount,
                                           com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision decision);

    /**
     * 根据举报裁定更新信用积分。
     * <p>
     * 当举报被裁定为成立或不成立时调用此方法，根据裁定结果更新用户的信用积分。
     * 
     * @param reporterId 举报人用户 ID
     * @param targetUserId 被举报人用户 ID
     * @param decision 裁定结果（成立或不成立）
     */
    void updateCreditByReportAdjudication(Long reporterId, Long targetUserId, 
        com.campushub.campusbackend.domain.report.enums.AdjudicateDecision decision);
    
    /**
     * 通用的信用积分更新方法。
     * <p>
     * 根据变化类型和相关 ID 更新用户的信用积分，并记录变化历史。
     * 该方法会：
     * <ul>
     *   <li>获取或创建用户的信用记录</li>
     *   <li>更新信用分数</li>
     *   <li>保存信用变化记录</li>
     * </ul>
     *
     * @param userId 用户 ID
     * @param changeAmount 变化量（正数为增加，负数为减少），使用 Double 类型
     * @param changeType 变化类型（如 REVIEW_RATING）
     * @param relatedId 关联的业务 ID（如 reviewId、orderid 等），可为空
     */
    void updateCreditWithRecord(Long userId, Double changeAmount,
                               CreditChangeType changeType, Long relatedId);

    /**
     * 评价过期自动截止时的信用处理。
     * <p>
     * 未评价方：固定基数 -3.0 × 自身权重（违规惩罚）。
     * 已评价方：复用评分公式，默认评分 3.5（基础补偿）。
     *
     * @param nonReviewerId 未评价方用户 ID
     * @param reviewerId 已评价方用户 ID
     * @param orderId 关联订单 ID
     */
    void updateCreditByReviewExpiry(Long nonReviewerId, Long reviewerId, Long orderId);

}
