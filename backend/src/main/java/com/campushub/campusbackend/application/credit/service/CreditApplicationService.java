package com.campushub.campusbackend.application.credit.service;

import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditRecordPageResponse;

/**
 * 信用应用服务接口。
 */
public interface CreditApplicationService {

    /**
     * 获取当前用户信用信息。
     *
     * @param currentUserId 当前用户ID
     * @return 信用响应
     */
    CreditResponse getCurrentUserCredit(Long currentUserId);

    /**
     * 获取指定用户信用信息。
     *
     * @param userId 目标用户ID
     * @return 信用响应
     */
    CreditResponse getUserCredit(Long userId);

    /**
     * 获取用户信用变动记录。
     *
     * @param userId 用户ID
     * @param query 查询参数
     * @return 信用变动记录分页响应
     */
    CreditRecordPageResponse listCreditRecords(Long userId, CreditRecordListQuery query);
}
