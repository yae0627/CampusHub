package com.campushub.campusbackend.domain.report.repository;

import com.campushub.campusbackend.domain.report.model.Report;
import java.util.List;
import java.util.Optional;

/**
 * 举报仓储接口。
 */
public interface ReportRepository {

    /**
     * 根据ID查询举报。
     *
     * @param reportId 举报ID
     * @return 举报实体
     */
    Optional<Report> findById(Long reportId);

    /**
     * 分页查询举报列表。
     *
     * @param status   举报状态筛选，可为空
     * @param page     页码，从1开始
     * @param pageSize 每页条数
     * @return 举报列表
     */
    List<Report> findAll(String status, int page, int pageSize);

    /**
     * 统计举报总数。
     *
     * @param status 举报状态筛选，可为空
     * @return 总数
     */
    long count(String status);

    /**
     * 保存举报。
     *
     * @param report 举报实体
     */
    void save(Report report);

    /**
     * 检查同一用户对同一目标是否已存在处理中的举报。
     *
     * @param reporterId 举报人ID
     * @param targetType 目标类型
     * @param targetId   目标ID
     * @return true 表示已存在
     */
    boolean existsPendingByReporterAndTarget(Long reporterId, String targetType, Long targetId);
}
