package com.campushub.campusbackend.infrastructure.persistence.credit.jpa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 信用仓储。
 */
public interface SpringDataCreditJpaRepository extends JpaRepository<CreditJpaEntity, Long> {
    /**
     * 根据用户ID查询信用信息。
     *
     * @param userId 用户ID
     * @return 信用信息 Optional
     */
    Optional<CreditJpaEntity> findByUserId(Long userId);

    /**
     * 根据用户ID列表批量查询信用信息。
     *
     * @param userIds 用户ID列表
     * @return 信用信息列表
     */
    List<CreditJpaEntity> findByUserIdIn(List<Long> userIds);

    /**
     * 检查用户是否存在信用记录。
     *
     * @param userId 用户ID
     * @return 如果存在返回 true，否则返回 false
     */
    boolean existsByUserId(Long userId);
}
