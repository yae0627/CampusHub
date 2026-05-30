package com.campushub.campusbackend.application.credit.impl;

import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.application.credit.dto.response.CreditRecordPageResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRecordRepository;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 信用应用服务单元测试。
 * <p>
 * 测试对象：{@link CreditApplicationServiceImpl}，管理用户信用分的应用层逻辑，
 * 包括获取用户信用、信用历史查询、等级评估等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>信用查询：获取指定用户的当前信用分、等级、变更趋势</li>
 *   <li>历史统计：查询用户信用分的变更记录、每条变更的原因、时间戳</li>
 *   <li>等级查询：根据信用分获取用户当前等级、等级对应的权限/限制</li>
 *   <li>异常处理：用户不存在、数据不一致的异常处理</li>
 * </ul>
 * <p>
 * 集成场景：CreditRepository数据访问、信用等级映射逻辑。
 */
@ExtendWith(MockitoExtension.class)
class CreditApplicationServiceImplTest {

    @Mock
    private CreditRepository creditRepository;
    @Mock
    private CreditRecordRepository creditRecordRepository;

    @InjectMocks
    private CreditApplicationServiceImpl service;

    @Test
    void getCurrentUserCredit_shouldDelegateToGetUserCredit() {
        Credit credit = TestDataFactory.createCredit(1L, 85.0);
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.of(credit));

        CreditResponse response = service.getCurrentUserCredit(1L);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
    }

    @Test
    void getUserCredit_found_shouldReturnResponse() {
        Credit credit = TestDataFactory.createCredit(1L, 90.0);
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.of(credit));

        CreditResponse response = service.getUserCredit(1L);

        assertEquals(1L, response.getUserId());
        assertNotNull(response.getCreditScore());
        assertNotNull(response.getLevel());
        assertEquals(0, response.getViolationCount());
    }

    @Test
    void getUserCredit_notFound_shouldThrow() {
        when(creditRepository.findByUserId(1L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getUserCredit(1L));
        assertEquals(ErrorCode.CREDIT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void getUserCredit_nullUserId_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.getUserCredit(null));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void getUserCredit_zeroUserId_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.getUserCredit(0L));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void listCreditRecords_shouldReturnPaginatedResponse() {
        when(creditRecordRepository.findByUserId(eq(1L), any())).thenReturn(List.of());
        when(creditRecordRepository.countByUserId(1L)).thenReturn(0L);

        CreditRecordListQuery query = new CreditRecordListQuery();
        CreditRecordPageResponse response = service.listCreditRecords(1L, query);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
        assertTrue(response.getItems().isEmpty());
    }

    @Test
    void listCreditRecords_nullQuery_shouldNotThrow() {
        when(creditRecordRepository.findByUserId(eq(1L), any())).thenReturn(List.of());
        when(creditRecordRepository.countByUserId(1L)).thenReturn(0L);

        assertDoesNotThrow(() -> service.listCreditRecords(1L, null));
    }

    @Test
    void listCreditRecords_nullUserId_shouldThrow() {
        assertThrows(BusinessException.class, () -> service.listCreditRecords(null, null));
    }
}
