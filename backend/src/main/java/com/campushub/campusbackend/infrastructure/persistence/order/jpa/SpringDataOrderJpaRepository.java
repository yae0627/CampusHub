package com.campushub.campusbackend.infrastructure.persistence.order.jpa;

import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 订单仓储。
 */
public interface SpringDataOrderJpaRepository extends JpaRepository<OrderJpaEntity, Long> {

    /**
     * 根据需求ID查询订单。
     */
    Optional<OrderJpaEntity> findByDemandId(Long demandId);

    /**
     * 检查指定需求是否已有关联订单。
     */
    boolean existsByDemandId(Long demandId);

    /**
     * 查询作为发布方的订单，支持状态过滤。
     */
    @Query("SELECT o FROM OrderJpaEntity o WHERE o.clientId = :userId " +
        "AND (:status IS NULL OR o.status = :status)")
    Page<OrderJpaEntity> findByClientId(@Param("userId") Long userId,
                                        @Param("status") OrderStatus status,
                                        Pageable pageable);

    /**
     * 查询作为接单方的订单，支持状态过滤。
     */
    @Query("SELECT o FROM OrderJpaEntity o WHERE o.providerId = :userId " +
        "AND (:status IS NULL OR o.status = :status)")
    Page<OrderJpaEntity> findByProviderId(@Param("userId") Long userId,
                                          @Param("status") OrderStatus status,
                                          Pageable pageable);

    /**
     * 查询用户作为任意一方的订单，支持状态过滤。
     */
    @Query("SELECT o FROM OrderJpaEntity o WHERE (o.clientId = :userId OR o.providerId = :userId) " +
        "AND (:status IS NULL OR o.status = :status)")
    Page<OrderJpaEntity> findByUserId(@Param("userId") Long userId,
                                      @Param("status") OrderStatus status,
                                      Pageable pageable);

    /**
     * 统计作为发布方的订单数量，支持状态过滤。
     */
    @Query("SELECT COUNT(o) FROM OrderJpaEntity o WHERE o.clientId = :userId " +
        "AND (:status IS NULL OR o.status = :status)")
    long countByClientId(@Param("userId") Long userId, @Param("status") OrderStatus status);

    /**
     * 统计作为接单方的订单数量，支持状态过滤。
     */
    @Query("SELECT COUNT(o) FROM OrderJpaEntity o WHERE o.providerId = :userId " +
        "AND (:status IS NULL OR o.status = :status)")
    long countByProviderId(@Param("userId") Long userId, @Param("status") OrderStatus status);

    /**
     * 统计用户作为任意一方的订单数量。
     */
    @Query("SELECT COUNT(o) FROM OrderJpaEntity o WHERE (o.clientId = :userId OR o.providerId = :userId) " +
        "AND (:status IS NULL OR o.status = :status)")
    long countByUserId(@Param("userId") Long userId, @Param("status") OrderStatus status);
}
