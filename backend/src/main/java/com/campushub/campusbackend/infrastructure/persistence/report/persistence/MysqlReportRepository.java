package com.campushub.campusbackend.infrastructure.persistence.report.persistence;

import com.campushub.campusbackend.domain.report.enums.ReportStatus;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import com.campushub.campusbackend.domain.report.model.Report;
import com.campushub.campusbackend.domain.report.repository.ReportRepository;
import com.campushub.campusbackend.infrastructure.persistence.report.jpa.ReportImageJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.report.jpa.ReportJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.report.jpa.SpringDataReportImageJpaRepository;
import com.campushub.campusbackend.infrastructure.persistence.report.jpa.SpringDataReportJpaRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的举报仓储实现。
 * <p>
 * 图片通过关联表 report_images 存储，与图片模块独立管理。
 */
@Repository
@Primary
public class MysqlReportRepository implements ReportRepository {
    private final SpringDataReportJpaRepository jpaRepository;
    private final SpringDataReportImageJpaRepository imageJpaRepository;

    public MysqlReportRepository(
        SpringDataReportJpaRepository jpaRepository,
        SpringDataReportImageJpaRepository imageJpaRepository
    ) {
        this.jpaRepository = jpaRepository;
        this.imageJpaRepository = imageJpaRepository;
    }

    @Override
    public Optional<Report> findById(Long reportId) {
        Optional<Report> result = jpaRepository.findById(reportId).map(this::toDomain);
        result.ifPresent(r -> r.setImages(loadImageIds(r.getReportId())));
        return result;
    }

    @Override
    public List<Report> findAll(String status, int page, int pageSize) {
        Specification<ReportJpaEntity> spec = buildSpecification(status);
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 20 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize, Sort.by(Sort.Direction.DESC, "createdDate"));
        return jpaRepository.findAll(spec, pageable).stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public long count(String status) {
        Specification<ReportJpaEntity> spec = buildSpecification(status);
        return jpaRepository.count(spec);
    }

    @Override
    public void save(Report report) {
        ReportJpaEntity saved = jpaRepository.save(toEntity(report));
        report.setReportId(saved.getReportId());
        saveImages(saved.getReportId(), report.getImages());
    }

    @Override
    public boolean existsPendingByReporterAndTarget(Long reporterId, String targetType, Long targetId) {
        Specification<ReportJpaEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("reporterId"), reporterId));
            predicates.add(cb.equal(root.get("targetType"), ReportTargetType.valueOf(targetType.toUpperCase(Locale.ROOT))));
            predicates.add(cb.equal(root.get("targetId"), targetId));
            predicates.add(cb.equal(root.get("status"), ReportStatus.PENDING));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return jpaRepository.count(spec) > 0;
    }

    private Specification<ReportJpaEntity> buildSpecification(String status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                ReportStatus reportStatus = ReportStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
                predicates.add(cb.equal(root.get("status"), reportStatus));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Report toDomain(ReportJpaEntity entity) {
        Report report = new Report();
        report.setReportId(entity.getReportId());
        report.setReporterId(entity.getReporterId());
        report.setTargetType(entity.getTargetType());
        report.setTargetId(entity.getTargetId());
        report.setReason(entity.getReason());
        report.setStatus(entity.getStatus());
        report.setDecision(entity.getDecision());
        report.setAdjudicateReason(entity.getAdjudicateReason());
        report.setHandlerId(entity.getHandlerId());
        report.setCreatedDate(entity.getCreatedDate());
        report.setHandledDate(entity.getHandledDate());
        return report;
    }

    private ReportJpaEntity toEntity(Report report) {
        ReportJpaEntity entity = new ReportJpaEntity();
        entity.setReportId(report.getReportId());
        entity.setReporterId(report.getReporterId());
        entity.setTargetType(report.getTargetType());
        entity.setTargetId(report.getTargetId());
        entity.setReason(report.getReason());
        entity.setStatus(report.getStatus());
        entity.setDecision(report.getDecision());
        entity.setAdjudicateReason(report.getAdjudicateReason());
        entity.setHandlerId(report.getHandlerId());
        entity.setCreatedDate(report.getCreatedDate() != null ? report.getCreatedDate() : LocalDateTime.now());
        entity.setHandledDate(report.getHandledDate());
        return entity;
    }

    private List<Long> loadImageIds(Long reportId) {
        if (reportId == null) {
            return List.of();
        }
        return imageJpaRepository.findByReportIdOrderByDisplayOrderAsc(reportId).stream()
            .map(ReportImageJpaEntity::getImageId)
            .toList();
    }

    private Map<Long, List<Long>> batchLoadImageIds(List<Long> reportIds) {
        if (reportIds == null || reportIds.isEmpty()) {
            return Map.of();
        }
        return imageJpaRepository.findByReportIdInOrderByDisplayOrderAsc(reportIds).stream()
            .collect(Collectors.groupingBy(
                ReportImageJpaEntity::getReportId,
                LinkedHashMap::new,
                Collectors.mapping(ReportImageJpaEntity::getImageId, Collectors.toList())
            ));
    }

    private void saveImages(Long reportId, List<Long> imageIds) {
        if (reportId == null) {
            return;
        }
        imageJpaRepository.deleteByReportId(reportId);
        if (imageIds == null || imageIds.isEmpty()) {
            return;
        }
        List<ReportImageJpaEntity> entities = new ArrayList<>();
        int order = 0;
        for (Long imageId : imageIds) {
            if (imageId == null) {
                continue;
            }
            ReportImageJpaEntity entity = new ReportImageJpaEntity();
            entity.setReportId(reportId);
            entity.setImageId(imageId);
            entity.setDisplayOrder(order++);
            entity.setCreatedDate(LocalDateTime.now());
            entities.add(entity);
        }
        imageJpaRepository.saveAll(entities);
    }
}
