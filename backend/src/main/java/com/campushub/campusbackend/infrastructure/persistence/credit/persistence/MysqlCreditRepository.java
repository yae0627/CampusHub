package com.campushub.campusbackend.infrastructure.persistence.credit.persistence;

import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.infrastructure.persistence.credit.jpa.CreditJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.credit.jpa.SpringDataCreditJpaRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的信用仓储实现。
 */
@Repository
@Primary
public class MysqlCreditRepository implements CreditRepository {
    private final SpringDataCreditJpaRepository jpaRepository;

    public MysqlCreditRepository(SpringDataCreditJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Credit> findByUserId(Long userId) {
        return jpaRepository.findByUserId(userId).map(this::toDomain);
    }

    @Override
    public Map<Long, Credit> findByUserIds(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new HashMap<>();
        }
        List<CreditJpaEntity> entities = jpaRepository.findByUserIdIn(userIds);
        Map<Long, Credit> result = new HashMap<>(entities.size());
        for (CreditJpaEntity entity : entities) {
            result.put(entity.getUserId(), toDomain(entity));
        }
        return result;
    }

    @Override
    public boolean existsByUserId(Long userId) {
        return jpaRepository.existsByUserId(userId);
    }

    @Override
    public void save(Credit credit) {
        CreditJpaEntity saved = jpaRepository.save(toEntity(credit));
        credit.setCreditId(saved.getCreditId());
    }

    /**
     * 将域模型转换为 JPA 实体。
     */
    private CreditJpaEntity toEntity(Credit credit) {
        CreditJpaEntity entity = new CreditJpaEntity();
        entity.setCreditId(credit.getCreditId());
        entity.setUserId(credit.getUserId());
        entity.setCreditScore(credit.getCreditScore());
        entity.setLevel(credit.getLevel());
        entity.setViolationCount(credit.getViolationCount());
        entity.setUpdatedDate(credit.getUpdatedDate());
        return entity;
    }

    /**
     * 将 JPA 实体转换为域模型。
     */
    private Credit toDomain(CreditJpaEntity entity) {
        return new Credit(
            entity.getCreditId(),
            entity.getUserId(),
            entity.getCreditScore(),
            entity.getLevel(),
            entity.getViolationCount(),
            entity.getUpdatedDate()
        );
    }
}
