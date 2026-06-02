package com.campushub.campusbackend.infrastructure.persistence.credit.persistence;

import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.domain.credit.model.CreditRecord;
import com.campushub.campusbackend.domain.credit.repository.CreditRecordRepository;
import com.campushub.campusbackend.infrastructure.persistence.credit.jpa.CreditRecordJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.credit.jpa.SpringDataCreditRecordJpaRepository;

import java.util.List;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的信用变动记录仓储实现。
 */
@Repository
@Primary
public class MysqlCreditRecordRepository implements CreditRecordRepository {
    private final SpringDataCreditRecordJpaRepository jpaRepository;

    public MysqlCreditRecordRepository(SpringDataCreditRecordJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<CreditRecord> findByUserId(Long userId, CreditRecordListQuery query) {
        int page = query.getPage() - 1;
        int pageSize = query.getPageSize();
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdDate"));
        return jpaRepository.findByUserId(userId, pageable).stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public long countByUserId(Long userId) {
        return jpaRepository.countByUserId(userId);
    }

    @Override
    public void save(CreditRecord record) {
        CreditRecordJpaEntity saved = jpaRepository.save(toEntity(record));
        record.setRecordId(saved.getRecordId());
    }

    /**
     * 将域模型转换为 JPA 实体。
     */
    private CreditRecordJpaEntity toEntity(CreditRecord record) {
        CreditRecordJpaEntity entity = new CreditRecordJpaEntity();
        entity.setRecordId(record.getRecordId());
        entity.setUserId(record.getUserId());
        entity.setDelta(record.getDelta());
        entity.setReason(record.getReason());
        entity.setRelatedId(record.getRelatedId());
        entity.setCreatedDate(record.getCreatedDate());
        return entity;
    }

    /**
     * 将 JPA 实体转换为域模型。
     */
    private CreditRecord toDomain(CreditRecordJpaEntity entity) {
        return new CreditRecord(
            entity.getRecordId(),
            entity.getUserId(),
            entity.getDelta(),
            entity.getReason(),
            entity.getRelatedId(),
            entity.getCreatedDate()
        );
    }
}
