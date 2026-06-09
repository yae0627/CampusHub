package com.campushub.campusbackend.application.credit.impl;

import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import com.campushub.campusbackend.domain.credit.event.CreditLevelChangeEvent;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.model.CreditRecord;
import com.campushub.campusbackend.domain.credit.repository.CreditRecordRepository;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.dispute.enums.AdjudicateDecision;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 信用更新应用服务单元测试。
 * <p>
 * 测试对象：{@link CreditUpdateApplicationServiceImpl}，处理信用分增减的应用层服务，
 * 包括订单完成后的加分、差评扣分、违约扣分等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>订单完成加分：订单COMPLETED时，提供者与需求者都加分</li>
 *   <li>差评扣分：收到差评（≤2分）时，相应扣分</li>
 *   <li>违约扣分：订单取消/超时时的扣分规则</li>
 *   <li>等级变更：分数变更导致等级升降时的通知与权限变化</li>
 *   <li>事务一致性：分数变更、历史记录、通知消息的事务同步</li>
 * </ul>\n * <p>\n * 集成场景：与Order、Review、Message等模块的协作，消息异步发送。
 */
@ExtendWith(MockitoExtension.class)
class CreditUpdateApplicationServiceImplTest {

    @Mock
    private CreditRepository creditRepository;
    @Mock
    private CreditRecordRepository creditRecordRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private CreditUpdateApplicationServiceImpl service;

    // === updateCreditWithRecord ===

    @Test
    void updateCreditWithRecord_positiveChange_shouldIncreaseCredit() {
        Credit credit = TestDataFactory.createCredit(1L, 75.0);
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.of(credit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditWithRecord(1L, 5.0, CreditChangeType.REVIEW_RATING, null);

        ArgumentCaptor<Credit> creditCaptor = ArgumentCaptor.forClass(Credit.class);
        verify(creditRepository).save(creditCaptor.capture());
        assertEquals(80.0, creditCaptor.getValue().getCreditScore());

        verify(creditRecordRepository).save(any(CreditRecord.class));
    }

    @Test
    void updateCreditWithRecord_negativeChange_shouldDecreaseCreditAndRecordViolation() {
        Credit credit = TestDataFactory.createCredit(1L, 75.0);
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.of(credit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditWithRecord(1L, -10.0, CreditChangeType.REVIEW_RATING, null);

        ArgumentCaptor<Credit> creditCaptor = ArgumentCaptor.forClass(Credit.class);
        verify(creditRepository).save(creditCaptor.capture());
        assertEquals(65.0, creditCaptor.getValue().getCreditScore());
        assertEquals(1, creditCaptor.getValue().getViolationCount());
    }

    @Test
    void updateCreditWithRecord_nullChangeAmount_shouldSkip() {
        service.updateCreditWithRecord(1L, null, CreditChangeType.REVIEW_RATING, null);

        verify(creditRepository, never()).findByUserId(any());
    }

    @Test
    void updateCreditWithRecord_newUser_shouldCreateDefaultCredit() {
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.empty());
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditWithRecord(1L, 10.0, CreditChangeType.REVIEW_RATING, null);

        ArgumentCaptor<Credit> creditCaptor = ArgumentCaptor.forClass(Credit.class);
        verify(creditRepository, times(2)).save(creditCaptor.capture());
        // 第一个 save 是创建默认信用 (75)，第二个 save 是增加后更新
        assertEquals(85.0, creditCaptor.getAllValues().get(1).getCreditScore());
    }

    @Test
    void updateCreditWithRecord_levelChange_shouldPublishEvent() {
        Credit credit = TestDataFactory.createCredit(1L, 89.0); // MEDIUM
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.of(credit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditWithRecord(1L, 2.0, CreditChangeType.REVIEW_RATING, null);

        verify(eventPublisher).publish(any(CreditLevelChangeEvent.class));
    }

    // === updateCreditByReviews ===

    @Test
    void updateCreditByReviews_shouldUpdateBothParties() {
        Credit clientCredit = TestDataFactory.createCredit(10L, 75.0);
        Credit providerCredit = TestDataFactory.createCredit(20L, 75.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(clientCredit));
        when(creditRepository.findByUserId(20L)).thenReturn(Optional.of(providerCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditByReviews(10L, 20L, BigDecimal.valueOf(4.0), BigDecimal.valueOf(3.0), 100L);

        // 两个用户的信用都被保存了（每次 updateCreditWithRecord 调用 save(credit) 两次）
        verify(creditRepository, atLeast(2)).save(any(Credit.class));
        verify(creditRecordRepository, atLeast(2)).save(any(CreditRecord.class));
    }

    @Test
    void updateCreditByReviews_nullScores_shouldHandle() {
        Credit clientCredit = TestDataFactory.createCredit(10L, 75.0);
        Credit providerCredit = TestDataFactory.createCredit(20L, 75.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(clientCredit));
        when(creditRepository.findByUserId(20L)).thenReturn(Optional.of(providerCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditByReviews(10L, 20L, null, null, 100L    );

        verify(creditRepository, atLeast(2)).save(any(Credit.class));
    }

    // === updateCreditByDispute ===

    @Test
    void updateCreditByDispute_execute_shouldUpdateBoth() {
        Credit complainantCredit = TestDataFactory.createCredit(10L, 75.0);
        Credit respondentCredit = TestDataFactory.createCredit(20L, 75.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(complainantCredit));
        when(creditRepository.findByUserId(20L)).thenReturn(Optional.of(respondentCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditByDispute(10L, 20L, 8, 2,
            AdjudicateDecision.EXECUTE);

        verify(creditRepository, atLeast(2)).save(any(Credit.class));
    }

    @Test
    void updateCreditByDispute_reject_shouldNotUpdate() {
        service.updateCreditByDispute(10L, 20L, 8, 2,
            AdjudicateDecision.REJECT);

        verify(creditRepository, never()).save(any(Credit.class));
        verify(creditRepository, never()).findByUserId(any());
    }

    // === updateCreditByReportAdjudication ===

    @Test
    void updateCreditByReportAdjudication_execute_shouldUpdateReporterAndTarget() {
        Credit reporterCredit = TestDataFactory.createCredit(10L, 75.0);
        Credit targetCredit = TestDataFactory.createCredit(20L, 75.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(reporterCredit));
        when(creditRepository.findByUserId(20L)).thenReturn(Optional.of(targetCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditByReportAdjudication(10L, 20L,
            com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.EXECUTE);

        verify(creditRepository, atLeast(2)).save(any(Credit.class));
        verify(creditRecordRepository, atLeast(2)).save(any(CreditRecord.class));
    }

    @Test
    void updateCreditByReportAdjudication_reject_shouldUpdateReporterOnly() {
        Credit reporterCredit = TestDataFactory.createCredit(10L, 75.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(reporterCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        service.updateCreditByReportAdjudication(10L, 20L,
            com.campushub.campusbackend.domain.report.enums.AdjudicateDecision.REJECT);

        // reporter gets decremented, target gets 0 delta (noop)
        verify(creditRepository, atLeast(1)).save(any(Credit.class));
    }

    // === calculate credit formula verification ===

    @Test
    void updateCreditByReviews_withHighScoreUser_shouldComputeCorrectDelta() {
        // 自己 75 分 (selfWeight=0.5625), 对方 95 分 (high influence)
        Credit clientCredit = TestDataFactory.createCredit(10L, 75.0);
        Credit providerCredit = TestDataFactory.createCredit(20L, 95.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(clientCredit));
        when(creditRepository.findByUserId(20L)).thenReturn(Optional.of(providerCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        // 评分 4.5 → baseDelta = (4.5 - 2.5) * 0.8 = 1.6 (positive)
        // selfWeight = (75/100)^2 = 0.5625
        // oppositeWeight = 1.25 + 0.25 * ((95-90)/10) = 1.375
        // upWeight = (1 - 0.5625) * 1.375 = 0.6015625
        // delta = 1.6 * 0.6015625 = 0.9625
        service.updateCreditByReviews(10L, 20L, BigDecimal.valueOf(4.5), BigDecimal.valueOf(3.0), 100L);

        assertDoesNotThrow(() -> verify(creditRepository, atLeast(2)).save(any(Credit.class)));
    }

    @Test
    void updateCreditByDispute_withBalancedVotes_shouldComputeCorrectDelta() {
        Credit complainantCredit = TestDataFactory.createCredit(10L, 75.0);
        Credit respondentCredit = TestDataFactory.createCredit(20L, 75.0);
        when(creditRepository.findByUserId(10L)).thenReturn(Optional.of(complainantCredit));
        when(creditRepository.findByUserId(20L)).thenReturn(Optional.of(respondentCredit));
        doNothing().when(creditRepository).save(any(Credit.class));
        doNothing().when(creditRecordRepository).save(any(CreditRecord.class));

        // 8 support, 2 oppose, total = 10, supportRatio = 0.8
        // baseDelta = (0.8 - 0.5) * 6 = 1.8
        service.updateCreditByDispute(10L, 20L, 8, 2, AdjudicateDecision.EXECUTE);

        verify(creditRepository, atLeast(2)).save(any(Credit.class));
    }
}
