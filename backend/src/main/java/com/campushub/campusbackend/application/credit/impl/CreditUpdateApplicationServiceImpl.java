package com.campushub.campusbackend.application.credit.impl;

import com.campushub.campusbackend.application.credit.service.CreditUpdateApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.event.CreditChangeEvent;
import com.campushub.campusbackend.domain.credit.event.CreditLevelChangeEvent;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.model.CreditRecord;
import com.campushub.campusbackend.domain.credit.repository.CreditRecordRepository;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;

import java.math.BigDecimal;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 信用积分更新应用服务实现。
 * <p>
 * 提供信用积分的更新操作，包括：
 * <ul>
 *   <li>根据订单评价更新信用</li>
 *   <li>根据举报裁定更新信用</li>
 *   <li>通用的信用更新及记录</li>
 *   <li>信用分数的增减</li>
 * </ul>
 */
@Service
public class CreditUpdateApplicationServiceImpl implements CreditUpdateApplicationService {
    
    private static final Logger logger = LoggerFactory.getLogger(CreditUpdateApplicationServiceImpl.class);
    
    private final CreditRepository creditRepository;
    private final CreditRecordRepository creditRecordRepository;
    private final DomainEventPublisher eventPublisher;
    
    public CreditUpdateApplicationServiceImpl(CreditRepository creditRepository,
                                            CreditRecordRepository creditRecordRepository,
                                            DomainEventPublisher eventPublisher) {
        this.creditRepository = Objects.requireNonNull(creditRepository, "creditRepository cannot be null");
        this.creditRecordRepository = Objects.requireNonNull(creditRecordRepository, "creditRecordRepository cannot be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher cannot be null");
    }
    
    @Override
    @Transactional
    public void updateCreditByReviews(Long clientId, Long providerId,
                                     BigDecimal clientScore, BigDecimal providerScore, Long relatedOrderId) {
        try {
            logger.info("根据订单评价更新信用: 需求方={}, 评分={}, 协助方={}, 评分={}",
                clientId, clientScore, providerId, providerScore);
            
            // 转换为 Double 类型（项目内部使用 Double）
            double clientScoreDouble = clientScore == null ? 0.0 : clientScore.doubleValue();
            double providerScoreDouble = providerScore == null ? 0.0 : providerScore.doubleValue();

            // 计算双方的信用变化
            double clientCreditDelta = calculateCreditDeltaByReviewScore(clientScoreDouble, clientId, providerId);
            double providerCreditDelta = calculateCreditDeltaByReviewScore(providerScoreDouble, providerId, clientId);
            
            logger.debug("计算出的信用变化 - 需求方: {}, 协助方: {}", clientCreditDelta, providerCreditDelta);
            
            // 更新需求方信用
            updateCreditWithRecord(clientId, clientCreditDelta, 
                CreditChangeType.REVIEW_RATING, relatedOrderId);
            
            // 更新协助方信用
            updateCreditWithRecord(providerId, providerCreditDelta,
                CreditChangeType.REVIEW_RATING, relatedOrderId);
            
            logger.info("订单评价信用更新完成: 需求方={}, 协助方={}", clientId, providerId);
            
        } catch (Exception e) {
            logger.error("根据订单评价更新信用失败: clientId={}, providerId={}", clientId, providerId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "更新信用积分失败");
        }
    }

    @Override
    @Transactional
    public void updateCreditByDispute(Long complainantId, Long respondentId,
                                        int supportingCount, int opposingCount,
                                        com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision decision) {
        try {
            logger.info("根据纠纷裁定更新信用: 纠纷发起者ID={}, 被裁定人ID={}, 支持票数={}, 反对票数={}, 裁定结果={}",
                complainantId, respondentId, supportingCount, opposingCount, decision);
            
            if(decision == com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision.EXECUTE){
                Pair<Double, Double> creditDelta = calculateCreditDeltaByDispute(complainantId, respondentId, supportingCount, opposingCount);

                // 更新纠纷发起者信用
                updateCreditWithRecord(complainantId, creditDelta.getFirst(), 
                    CreditChangeType.DISPUTE_ADJUDICATE_EXECUTED, null);

                // 更新被裁定人信用
                updateCreditWithRecord(respondentId, creditDelta.getSecond(), 
                    CreditChangeType.DISPUTE_ADJUDICATE_EXECUTED, null);
            } else if(decision == com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision.REJECT){
                // 不进行信用变化
            }
            
            logger.info("纠纷裁定信用更新完成: 纠纷发起者ID={}, 被裁定人ID={}", complainantId, respondentId);
            
        } catch (Exception e) {
            logger.error("根据纠纷裁定更新信用失败: 纠纷发起者ID={}, 被裁定人ID={}, decision={}", 
                complainantId, respondentId, decision, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "更新信用积分失败");
        }
    }
    

    @Override
    @Transactional
    public void updateCreditByReportAdjudication(Long reporterId, Long targetUserId, com.campushub.campusbackend.domain.report.enums.AdjudicateDecision decision) {
        try{
            logger.info("根据举报裁定更新信用: 举报人ID={}, 被举报人ID={}, 裁定结果={}", reporterId, targetUserId, decision);
            
            // 根据裁定结果计算信用变化
            Pair<Double, Double> creditDelta = calculateCreditDeltaByReportAdjudication(decision, reporterId, targetUserId);

            // 更新举报人信用
            if(decision == com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.EXECUTE){
                updateCreditWithRecord(reporterId, creditDelta.getFirst(), 
                    CreditChangeType.REPORT_ADJUDICATE_EXECUTED, null);
            } else if(decision == com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.REJECT){
                updateCreditWithRecord(reporterId, creditDelta.getFirst(), 
                    CreditChangeType.REPORT_ADJUDICATE_REJECTED, null);
            }

            // 更新被举报人信用
            if(decision == com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.EXECUTE){
                updateCreditWithRecord(targetUserId, creditDelta.getSecond(), 
                    CreditChangeType.REPORT_ADJUDICATE_EXECUTED, null);
            } else if(decision == com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.REJECT){
                updateCreditWithRecord(targetUserId, creditDelta.getSecond(), 
                    CreditChangeType.REPORT_ADJUDICATE_REJECTED, null);
            }
            
            
            logger.info("举报裁定信用更新完成: 举报人ID={}, 被举报人ID={}", reporterId, targetUserId);
            
        } catch (Exception e) {
            logger.error("根据举报裁定更新信用失败: reporterId={}, targetUserId={}, decision={}", 
                reporterId, targetUserId, decision, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "更新信用积分失败");
        }
    }
    
    @Override
    @Transactional
    public void updateCreditWithRecord(Long userId, Double changeAmount,
                                      CreditChangeType changeType, Long relatedId) {
        try {
            logger.info("更新用户信用: userId={}, 变化={}, 类型={}, 关联ID={}",
                userId, changeAmount, changeType.name(), relatedId);
            
            if (changeAmount == null) {
                logger.warn("信用变化量为 null，跳过更新: userId={}", userId);
                return;
            }

            // 保留一位小数，避免浮点运算产生多余尾数
            changeAmount = Math.round(changeAmount * 10.0) / 10.0;

            // 获取或创建用户信用记录
            Credit credit = creditRepository.findByUserId(userId)
                .orElseGet(() -> {
                    logger.debug("用户尚无信用记录，创建默认信用: userId={}", userId);
                    Credit newCredit = new Credit();
                    newCredit.setUserId(userId);
                    creditRepository.save(newCredit);
                    return newCredit;
                });

            CreditLevel oldLevel = credit.getLevel();
            
            // 更新信用积分
            if (changeAmount > 0) {
                credit.increaseCredit(changeAmount);
                logger.debug("增加用户信用: userId={}, 增加量={}", userId, changeAmount);
            } else if (changeAmount < 0) {
                credit.decreaseCredit(Math.abs(changeAmount));
                credit.recordViolation(); // 记录违规行为
                logger.debug("减少用户信用: userId={}, 减少量={}", userId, Math.abs(changeAmount));
            }

            CreditLevel newLevel = credit.getLevel();
            if (!oldLevel.equals(newLevel)) {
                // 发布信用等级变更事件
                CreditLevelChangeEvent event = new CreditLevelChangeEvent(userId, oldLevel, newLevel);
                eventPublisher.publish(event);
            }
            
            // 保存更新后的 Credit
            creditRepository.save(credit);
            
            // 记录变化日志
            CreditRecord record = CreditRecord.createRecord(userId, changeAmount, changeType, relatedId);
            creditRecordRepository.save(record);

            // 发布信用变化事件
            CreditChangeEvent changeEvent = new CreditChangeEvent(userId, changeAmount, changeType, credit.getCreditScore(), relatedId);
            eventPublisher.publish(changeEvent);
            
            logger.info("用户信用更新完成: userId={}, 新积分={}, 变化={}", 
                userId, credit.getCreditScore(), changeAmount);
            
        } catch (Exception e) {
            logger.error("更新用户信用失败: userId={}", userId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "更新信用积分失败");
        }
    }

    /**
     * 根据用户自身信用计算自影响权重。(平方衰减函数)
     *
     * @param myCredit 用户信用
     * @return 权重
     */
    private double calculateSelfInfluenceWeight(Credit myCredit){
        return Math.pow((myCredit.getCreditScore() / 100.0), 2);        
    }

    /**
     * 根据信用计算对他人影响权重。(分段线性函数)
     *
     * @param oppositeCredit 对方信用
     * @return 权重
     */
    private double calculateToOtherInfluenceWeight(Credit influencerCredit){
        if(influencerCredit.getCreditScore() < 60){
            return 0.2 + 0.55 * (influencerCredit.getCreditScore() / 60.0);
        } else if(influencerCredit.getCreditScore() < 90){
            return 0.75 + 0.5 * ((influencerCredit.getCreditScore() - 60) / 30.0);
        } else {
            return 1.25 + 0.25 * ((influencerCredit.getCreditScore() - 90) / 10.0);
        }
    }

    /**
     * 根据评分归一化到变化向量。
     * 
     * @param score 评分
     * @return 变化向量
     */
    private double normalizeScoreToDelta(double score) {
        // 评分范围假设为 0.0 - 5.0，线性映射到 -2.0 - +2.0
        return (score - 2.5) * 0.8; // 2.5 是中间值，0.8 是缩放因子
    }
    
    /**
     * 根据投票结果归一化到变化向量。
     * 
     * @param supportingCount 支持票数
     * @param opposingCount 反对票数
     * @return 变化向量
     */
    private double normalizeVoteToDelta(int supportingCount, int opposingCount) {
        int totalVotes = supportingCount + opposingCount;
        if (totalVotes == 0) {
            return 0.0; // 没有投票时不改变信用
        }
        double supportRatio = (double) supportingCount / totalVotes;
        // 支持率高于 0.5 则增加信用，低于 0.5 则减少信用，线性映射到 -3.0 - +3.0
        return (supportRatio - 0.5) * 6.0; // 0.5 是中间值，6.0 是缩放因子
    }

    /**
     * @param score
     * @param myUserId
     * @param oppositeUserId
     * @return
     */
    
    @Override
    @Transactional
    public void updateCreditByReviewExpiry(Long nonReviewerId, Long reviewerId, Long orderId) {
        try {
            logger.info("评价过期自动截止信用处理: 未评价方={}, 已评价方={}, 订单ID={}",
                nonReviewerId, reviewerId, orderId);

            // 未评价方：固定基数 -3.0 × 自身权重
            Credit nonReviewerCredit = creditRepository.findByUserId(nonReviewerId).orElse(null);
            double nonReviewerSelfWeight = nonReviewerCredit != null
                ? calculateSelfInfluenceWeight(nonReviewerCredit) : 1.0;
            double penaltyDelta = -3.0 * nonReviewerSelfWeight;
            penaltyDelta = Math.round(penaltyDelta * 10.0) / 10.0;

            // 已评价方：复用评分公式，默认评分 3.5 → baseDelta = 0.8
            double reviewerDelta = calculateCreditDeltaByReviewScore(3.5, reviewerId, nonReviewerId);
            reviewerDelta = Math.round(reviewerDelta * 10.0) / 10.0;

            logger.debug("未评价方惩罚: userId={}, delta={}", nonReviewerId, penaltyDelta);
            logger.debug("已评价方补偿: userId={}, delta={}", reviewerId, reviewerDelta);

            // 更新未评价方信用（惩罚 + 记录违规）
            updateCreditWithRecord(nonReviewerId, penaltyDelta,
                CreditChangeType.REVIEW_EXPIRED, orderId);

            // 更新已评价方信用（基础分补偿）
            updateCreditWithRecord(reviewerId, reviewerDelta,
                CreditChangeType.REVIEW_EXPIRED, orderId);

            logger.info("评价过期信用处理完成: 订单ID={}", orderId);

        } catch (Exception e) {
            logger.error("评价过期信用处理失败: nonReviewerId={}, reviewerId={}, orderId={}",
                nonReviewerId, reviewerId, orderId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "评价过期信用更新失败");
        }
    }

    /**
     * 根据评分计算信用变化量。
     * <p>
     * 信用计算规则（可根据业务需求调整）：
     *
     * @param score 用户收到的评分
     * @return 信用变化量
     */
    private double calculateCreditDeltaByReviewScore(double score, Long myUserId, Long oppositeUserId) {
        // 获取双方当前信用信息
        Credit myCredit = creditRepository.findByUserId(myUserId).orElse(null);
        Credit oppositeCredit = creditRepository.findByUserId(oppositeUserId).orElse(null);

        // 计算双方的影响权重
        double myselfInfluenceWeight = myCredit != null ? calculateSelfInfluenceWeight(myCredit) : 1.0;
        double oppositeInfluenceWeight = oppositeCredit != null ? calculateToOtherInfluenceWeight(oppositeCredit) : 1.0;

        // 计算最终的信用变化量
        double downWeight = myselfInfluenceWeight * oppositeInfluenceWeight;
        double upWeight = (1 - myselfInfluenceWeight) * oppositeInfluenceWeight;

        double baseDelta = normalizeScoreToDelta(score);
        if(baseDelta > 0){
            return baseDelta * upWeight;
        } else {
            return baseDelta * downWeight;
        }
    }

    /**
     * 根据纠纷裁定计算信用变化量。
     * @param complainantId 纠纷发起者ID
     * @param respondentId 被裁定人ID
     * @param supportingCount 支持票数
     * @param opposingCount 反对票数
     * @return 纠纷发起者和被裁定人的信用变化量，前者为纠纷发起者的变化，后者为被裁定人的变化
     */
    Pair<Double, Double> calculateCreditDeltaByDispute(Long complainantId, Long respondentId,
                                                        int supportingCount, int opposingCount) {
        double complainantDelta = 0.0;
        double respondentDelta = 0.0;

        Credit complainantCredit = creditRepository.findByUserId(complainantId).orElse(null);
        Credit respondentCredit = creditRepository.findByUserId(respondentId).orElse(null);

        double complainantSelfWeight = complainantCredit != null ? calculateSelfInfluenceWeight(complainantCredit) : 1.0;
        double complainantToRespondentWeight = respondentCredit != null ? calculateToOtherInfluenceWeight(complainantCredit) : 1.0;

        double respondentSelfWeight = respondentCredit != null ? calculateSelfInfluenceWeight(respondentCredit) : 1.0;
        double respondentToComplainantWeight = complainantCredit != null ? calculateToOtherInfluenceWeight(respondentCredit) : 1.0;

        double baseDelta = normalizeVoteToDelta(supportingCount, opposingCount);
                                                            
        complainantDelta = baseDelta * complainantSelfWeight * complainantToRespondentWeight;
        respondentDelta = -baseDelta * respondentSelfWeight * respondentToComplainantWeight;

        return Pair.of(complainantDelta, respondentDelta);
    }

    /**
     * 根据举报裁定计算信用变化量。
     * 
     * @param decision 裁定结果
     * @param reporterId 举报人ID
     * @param targetUserId 被举报人ID
     * @return 举报人和被举报人的信用变化量，前者为举报人的变化，后者为被举报人的变化
     */

    private Pair<Double, Double> calculateCreditDeltaByReportAdjudication(com.campushub.campusbackend.domain.report.enums.AdjudicateDecision decision, Long reporterId, Long targetUserId) {
        double reporterDelta = 0.0;
        double targetDelta = 0.0;

        Credit reporterCredit = creditRepository.findByUserId(reporterId).orElse(null);
        Credit targetCredit = creditRepository.findByUserId(targetUserId).orElse(null);

        double reporterselfWeight = reporterCredit != null ? calculateSelfInfluenceWeight(reporterCredit) : 1.0;
        double reporterInfluenceWeight = targetCredit != null ? calculateToOtherInfluenceWeight(reporterCredit) : 1.0;

        double targetSelfWeight = targetCredit != null ? calculateSelfInfluenceWeight(targetCredit) : 1.0;

        if(decision == com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.EXECUTE){
            reporterDelta = 2.0 * reporterselfWeight;
            targetDelta = -3.0 * reporterInfluenceWeight * targetSelfWeight;
        } else if(decision == com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.REJECT){
            reporterDelta = -5.0 * reporterselfWeight;
            targetDelta = 0.0; // 驳回举报不影响被举报人信用
        }

        return Pair.of(reporterDelta, targetDelta);
    }

}
