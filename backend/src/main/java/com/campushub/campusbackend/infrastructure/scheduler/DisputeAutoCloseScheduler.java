package com.campushub.campusbackend.infrastructure.scheduler;

import com.campushub.campusbackend.domain.dispute.event.DisputeCompletedEvent;
import com.campushub.campusbackend.domain.dispute.model.Dispute;
import com.campushub.campusbackend.domain.dispute.repository.DisputeRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 纠纷自动关闭调度器。
 *
 * 两阶段自动流转：
 * 1. OPEN → PROCESSING：创建超过 7 天自动转入处理中
 * 2. PROCESSING → RESOLVED：转入处理中后超过 3 天（创建超 10 天）管理员未裁定，自动执行
 */
@Component
public class DisputeAutoCloseScheduler {

    private static final Logger logger = LoggerFactory.getLogger(DisputeAutoCloseScheduler.class);
    private static final int BATCH_SIZE = 50;

    private final DisputeRepository disputeRepository;
    private final DomainEventPublisher eventPublisher;

    public DisputeAutoCloseScheduler(DisputeRepository disputeRepository,
                                      DomainEventPublisher eventPublisher) {
        this.disputeRepository = disputeRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(cron = "17 */5 * * * *")
    @Transactional
    public void autoCloseExpiredDisputes() {
        processExpiredOpen();
        processExpiredProcessing();
    }

    /** 阶段一：OPEN 超过 7 天 → PROCESSING */
    private void processExpiredOpen() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(7);
        int page = 0;
        int count = 0;
        Page<Dispute> expired;
        do {
            expired = disputeRepository.findExpiredOpen(deadline, PageRequest.of(page, BATCH_SIZE));
            for (Dispute dispute : expired.getContent()) {
                try {
                    dispute.autoTransitionToProcessing();
                    disputeRepository.save(dispute);
                    eventPublisher.publish(buildEvent(dispute));
                    count++;
                    logger.info("纠纷自动转入处理中: disputeId={}, orderId={}",
                        dispute.getDisputeId(), dispute.getOrderId());
                } catch (Exception e) {
                    logger.error("自动转入 PROCESSING 失败: disputeId={}", dispute.getDisputeId(), e);
                }
            }
            page++;
        } while (expired.hasNext());
        if (count > 0) {
            logger.info("本次自动转入 PROCESSING {} 条", count);
        }
    }

    /** 阶段二：PROCESSING 超过 10 天（7+3） → RESOLVED */
    private void processExpiredProcessing() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(10);
        int page = 0;
        int count = 0;
        Page<Dispute> expired;
        do {
            expired = disputeRepository.findExpiredProcessing(deadline, PageRequest.of(page, BATCH_SIZE));
            for (Dispute dispute : expired.getContent()) {
                try {
                    dispute.autoResolve();
                    disputeRepository.save(dispute);
                    eventPublisher.publish(buildEvent(dispute));
                    count++;
                    logger.info("纠纷自动裁定关闭: disputeId={}, orderId={}",
                        dispute.getDisputeId(), dispute.getOrderId());
                } catch (Exception e) {
                    logger.error("自动裁定 RESOLVED 失败: disputeId={}", dispute.getDisputeId(), e);
                }
            }
            page++;
        } while (expired.hasNext());
        if (count > 0) {
            logger.info("本次自动裁定 RESOLVED {} 条", count);
        }
    }

    private DisputeCompletedEvent buildEvent(Dispute dispute) {
        return new DisputeCompletedEvent(
            dispute.getDisputeId(), dispute.getOrderId(),
            dispute.getComplainantId(), dispute.getRespondentId(),
            dispute.getStatus(), dispute.getResolution(),
            dispute.getSupportingCount(), dispute.getOpposingCount(),
            dispute.getResolvedDate(), dispute.getDecision()
        );
    }
}
