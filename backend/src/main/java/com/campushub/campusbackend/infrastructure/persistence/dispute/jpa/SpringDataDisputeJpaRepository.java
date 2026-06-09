package com.campushub.campusbackend.infrastructure.persistence.dispute.jpa;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 仓储接口，操作 DisputeJpaEntity。
 */
public interface SpringDataDisputeJpaRepository extends JpaRepository<DisputeJpaEntity, Long> {

    /**
     * 按订单 ID 查询纠纷。
     */
    Optional<DisputeJpaEntity> findByOrderId(Long orderId);

    /**
     * 检查订单是否已存在纠纷。
     */
    boolean existsByOrderId(Long orderId);

    /**
     * 按用户 ID 分页查询其相关的纠纷（投诉人或被投诉人）。
     */
    @Query("SELECT d FROM DisputeJpaEntity d WHERE d.complainantId = :userId OR d.respondentId = :userId ORDER BY d.createdDate DESC")
    Page<DisputeJpaEntity> findByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 分页查询所有纠纷（按创建时间倒序）。
     */
    Page<DisputeJpaEntity> findAllByOrderByCreatedDateDesc(Pageable pageable);

    /**
     * 查询状态为 OPEN 且创建时间早于指定时间的过期纠纷（应转入 PROCESSING）。
     */
    @Query("SELECT d FROM DisputeJpaEntity d WHERE d.status = 'OPEN' AND d.createdDate < :deadline")
    Page<DisputeJpaEntity> findExpiredOpenDisputes(@Param("deadline") LocalDateTime deadline, Pageable pageable);

    /**
     * 查询状态为 PROCESSING 且创建时间早于指定时间的过期纠纷（应自动裁定为 RESOLVED）。
     */
    @Query("SELECT d FROM DisputeJpaEntity d WHERE d.status = 'PROCESSING' AND d.createdDate < :deadline")
    Page<DisputeJpaEntity> findExpiredProcessingDisputes(@Param("deadline") LocalDateTime deadline, Pageable pageable);
}
