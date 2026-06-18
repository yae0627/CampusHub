package com.campushub.campusbackend.infrastructure.persistence.report.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 举报图片关联仓储。
 */
public interface SpringDataReportImageJpaRepository extends JpaRepository<ReportImageJpaEntity, Long> {

    /**
     * 根据举报 ID 查询所有关联图片，按显示顺序升序排列。
     *
     * @param reportId 举报 ID
     * @return 图片关联列表
     */
    List<ReportImageJpaEntity> findByReportIdOrderByDisplayOrderAsc(Long reportId);

    /**
     * 根据举报 ID 删除所有关联图片记录。
     *
     * @param reportId 举报 ID
     */
    void deleteByReportId(Long reportId);

    List<ReportImageJpaEntity> findByReportIdInOrderByDisplayOrderAsc(List<Long> reportIds);
}
