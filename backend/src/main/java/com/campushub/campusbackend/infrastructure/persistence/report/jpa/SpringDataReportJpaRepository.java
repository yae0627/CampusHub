package com.campushub.campusbackend.infrastructure.persistence.report.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data JPA 举报仓储。
 */
public interface SpringDataReportJpaRepository extends JpaRepository<ReportJpaEntity, Long>, JpaSpecificationExecutor<ReportJpaEntity> {
}
