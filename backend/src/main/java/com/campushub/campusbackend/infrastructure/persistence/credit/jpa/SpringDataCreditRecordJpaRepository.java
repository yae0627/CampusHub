package com.campushub.campusbackend.infrastructure.persistence.credit.jpa;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 信用变动记录仓储。
 */
public interface SpringDataCreditRecordJpaRepository extends JpaRepository<CreditRecordJpaEntity, Long> {
    /**
     * 根据用户ID查询信用变动记录。
     *
     * @param userId 用户ID
     * @param pageable 分页参数
     * @return 信用变动记录列表
     */
    List<CreditRecordJpaEntity> findByUserId(Long userId, Pageable pageable);

    /**
     * 统计用户的信用变动记录总数。
     *
     * @param userId 用户ID
     * @return 记录总数
     */
    long countByUserId(Long userId);
}
