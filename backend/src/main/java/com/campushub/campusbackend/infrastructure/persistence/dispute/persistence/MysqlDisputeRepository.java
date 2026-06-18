package com.campushub.campusbackend.infrastructure.persistence.dispute.persistence;

import com.campushub.campusbackend.domain.dispute.model.Dispute;
import com.campushub.campusbackend.domain.dispute.repository.DisputeRepository;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.DisputeImageJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.DisputeJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.SpringDataDisputeImageJpaRepository;
import com.campushub.campusbackend.infrastructure.persistence.dispute.jpa.SpringDataDisputeJpaRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * Dispute 仓储实现，基于 MySQL + JPA。
 * <p>
 * 图片通过关联表 dispute_images 存储，与图片模块独立管理。
 */
@Repository
public class MysqlDisputeRepository implements DisputeRepository {

    private final SpringDataDisputeJpaRepository jpaRepository;
    private final SpringDataDisputeImageJpaRepository imageJpaRepository;

    public MysqlDisputeRepository(
        SpringDataDisputeJpaRepository jpaRepository,
        SpringDataDisputeImageJpaRepository imageJpaRepository
    ) {
        this.jpaRepository = jpaRepository;
        this.imageJpaRepository = imageJpaRepository;
    }

    @Override
    public Optional<Dispute> findById(Long disputeId) {
        Optional<Dispute> result = jpaRepository.findById(disputeId)
            .map(this::toDomain);
        result.ifPresent(d -> d.setImages(loadImageIds(d.getDisputeId())));
        return result;
    }

    @Override
    public Optional<Dispute> findByOrderId(Long orderId) {
        Optional<Dispute> result = jpaRepository.findByOrderId(orderId)
            .map(this::toDomain);
        result.ifPresent(d -> d.setImages(loadImageIds(d.getDisputeId())));
        return result;
    }

    @Override
    public boolean existsByOrderId(Long orderId) {
        return jpaRepository.existsByOrderId(orderId);
    }

    @Override
    public Page<Dispute> findByUserId(Long userId, Pageable pageable) {
        return jpaRepository.findByUserId(userId, pageable)
            .map(this::toDomain);
    }

    @Override
    public Page<Dispute> findAll(Pageable pageable) {
        return jpaRepository.findAllByOrderByCreatedDateDesc(pageable)
            .map(this::toDomain);
    }

    @Override
    public void save(Dispute dispute) {
        DisputeJpaEntity entity = toEntity(dispute);
        DisputeJpaEntity saved = jpaRepository.save(entity);
        dispute.setDisputeId(saved.getDisputeId());
        saveImages(saved.getDisputeId(), dispute.getImages());
    }

    @Override
    public Page<Dispute> findExpiredOpen(LocalDateTime deadline, Pageable pageable) {
        return jpaRepository.findExpiredOpenDisputes(deadline, pageable)
            .map(this::toDomain);
    }

    @Override
    public Page<Dispute> findExpiredProcessing(LocalDateTime deadline, Pageable pageable) {
        return jpaRepository.findExpiredProcessingDisputes(deadline, pageable)
            .map(this::toDomain);
    }

    @Override
    public void deleteById(Long disputeId) {
        imageJpaRepository.deleteByDisputeId(disputeId);
        jpaRepository.deleteById(disputeId);
    }

    // ---------- 映射方法 ----------

    private Dispute toDomain(DisputeJpaEntity entity) {
        Dispute dispute = new Dispute();
        dispute.setDisputeId(entity.getDisputeId());
        dispute.setOrderId(entity.getOrderId());
        dispute.setComplainantId(entity.getComplainantId());
        dispute.setRespondentId(entity.getRespondentId());
        dispute.setReason(entity.getReason());
        dispute.setResolution(entity.getResolution());
        dispute.setDecision(entity.getDecision());
        dispute.setAdjudicateReason(entity.getAdjudicateReason());
        dispute.setStatus(entity.getStatus());
        dispute.setSupportingCount(entity.getSupportingCount());
        dispute.setOpposingCount(entity.getOpposingCount());
        dispute.setVersion(entity.getVersion());
        dispute.setCreatedDate(entity.getCreatedDate());
        dispute.setResolvedDate(entity.getResolvedDate());
        return dispute;
    }

    private DisputeJpaEntity toEntity(Dispute dispute) {
        DisputeJpaEntity entity = new DisputeJpaEntity();
        entity.setDisputeId(dispute.getDisputeId());
        entity.setOrderId(dispute.getOrderId());
        entity.setComplainantId(dispute.getComplainantId());
        entity.setRespondentId(dispute.getRespondentId());
        entity.setReason(dispute.getReason());
        entity.setResolution(dispute.getResolution());
        entity.setDecision(dispute.getDecision());
        entity.setAdjudicateReason(dispute.getAdjudicateReason());
        entity.setStatus(dispute.getStatus());
        entity.setSupportingCount(dispute.getSupportingCount());
        entity.setOpposingCount(dispute.getOpposingCount());
        entity.setVersion(dispute.getVersion());
        entity.setCreatedDate(dispute.getCreatedDate());
        entity.setResolvedDate(dispute.getResolvedDate());
        return entity;
    }

    private List<Long> loadImageIds(Long disputeId) {
        if (disputeId == null) {
            return List.of();
        }
        return imageJpaRepository.findByDisputeIdOrderByDisplayOrderAsc(disputeId).stream()
            .map(DisputeImageJpaEntity::getImageId)
            .toList();
    }

    private Map<Long, List<Long>> batchLoadImageIds(List<Long> disputeIds) {
        if (disputeIds == null || disputeIds.isEmpty()) {
            return Map.of();
        }
        return imageJpaRepository.findByDisputeIdInOrderByDisplayOrderAsc(disputeIds).stream()
            .collect(Collectors.groupingBy(
                DisputeImageJpaEntity::getDisputeId,
                LinkedHashMap::new,
                Collectors.mapping(DisputeImageJpaEntity::getImageId, Collectors.toList())
            ));
    }

    private void saveImages(Long disputeId, List<Long> imageIds) {
        if (disputeId == null) {
            return;
        }
        imageJpaRepository.deleteByDisputeId(disputeId);
        if (imageIds == null || imageIds.isEmpty()) {
            return;
        }
        List<DisputeImageJpaEntity> entities = new ArrayList<>();
        int order = 0;
        for (Long imageId : imageIds) {
            if (imageId == null) {
                continue;
            }
            DisputeImageJpaEntity entity = new DisputeImageJpaEntity();
            entity.setDisputeId(disputeId);
            entity.setImageId(imageId);
            entity.setDisplayOrder(order++);
            entity.setCreatedDate(LocalDateTime.now());
            entities.add(entity);
        }
        imageJpaRepository.saveAll(entities);
    }
}
