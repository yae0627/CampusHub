package com.campushub.campusbackend.domain.credit.repository;

import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.domain.credit.model.CreditRecord;
import java.util.List;

/**
 * 信用变动记录仓储接口。
 */
@SuppressWarnings("unused")
public interface CreditRecordRepository {

    /**
     * 按用户ID查询信用变动记录，支持分页。
     *
     * @param userId 用户ID
     * @param query 查询参数（分页信息）
     * @return 信用变动记录列表
     */
    List<CreditRecord> findByUserId(Long userId, CreditRecordListQuery query);

    /**
     * 统计用户的信用变动记录总数。
     *
     * @param userId 用户ID
     * @return 记录总数
     */
    long countByUserId(Long userId);

    /**
     * 保存信用变动记录。
     *
     * @param record 信用变动记录对象
     * @return 保存后的记录对象
     */
    void save(CreditRecord record);
}
