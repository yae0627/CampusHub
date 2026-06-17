package com.campushub.campusbackend.application.credit.impl;

import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.application.credit.dto.response.CreditRecordItemResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditRecordPageResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.service.CreditApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.model.CreditRecord;
import com.campushub.campusbackend.domain.credit.repository.CreditRecordRepository;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 信用应用服务实现。
 */
@Service
public class CreditApplicationServiceImpl implements CreditApplicationService {
    private final CreditRepository creditRepository;
    private final CreditRecordRepository creditRecordRepository;

    public CreditApplicationServiceImpl(CreditRepository creditRepository, 
                                       CreditRecordRepository creditRecordRepository) {
        this.creditRepository = Objects.requireNonNull(creditRepository, "creditRepository cannot be null");
        this.creditRecordRepository = Objects.requireNonNull(creditRecordRepository, "creditRecordRepository cannot be null");
    }

    @Override
    public CreditResponse getCurrentUserCredit(Long currentUserId) {
        return getUserCredit(currentUserId);
    }

    @Override
    public CreditResponse getUserCredit(Long userId) {
        requireUser(userId);
        Credit credit = creditRepository.findByUserId(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CREDIT_NOT_FOUND, "用户信用信息不存在"));
        return toCreditResponse(credit);
    }

    @Override
    public CreditRecordPageResponse listCreditRecords(Long userId, CreditRecordListQuery query) {
        requireUser(userId);
        if (query == null) {
            query = new CreditRecordListQuery();
        }

        List<CreditRecord> records = creditRecordRepository.findByUserId(userId, query);
        long total = creditRecordRepository.countByUserId(userId);

        List<CreditRecordItemResponse> items = records.stream()
            .map(this::toCreditRecordItemResponse)
            .collect(Collectors.toList());

        return new CreditRecordPageResponse(items, total, query.getPage(), query.getPageSize());
    }

    /**
     * 转换为信用响应。
     */
    private CreditResponse toCreditResponse(Credit credit) {
        return new CreditResponse(
            credit.getUserId(),
            BigDecimal.valueOf(credit.getCreditScore()),
            credit.getLevel().name(),
            credit.getViolationCount(),
            credit.getUpdatedDate()
        );
    }

    /**
     * 转换为信用记录项响应。
     */
    private CreditRecordItemResponse toCreditRecordItemResponse(CreditRecord record) {
        return new CreditRecordItemResponse(
            record.getRecordId(),
            record.getUserId(),
            BigDecimal.valueOf(record.getDelta()),
            record.getReason().name(),
            record.getRelatedId(),
            record.getCreatedDate()
        );
    }

    /**
     * 验证用户存在。
     */
    private void requireUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "userId cannot be null or less than 1");
        }
    }
}
