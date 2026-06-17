package com.campushub.campusbackend.infrastructure.persistence.order.jpa;

import com.campushub.campusbackend.domain.order.enums.OrderRequestStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA 接单请求仓储。
 */
public interface SpringDataOrderRequestJpaRepository extends JpaRepository<OrderRequestJpaEntity, Long> {

    /**
     * 查询指定需求下的所有接单请求，按创建时间升序。
     */
    List<OrderRequestJpaEntity> findByDemandIdOrderByCreatedDateAsc(Long demandId);

    /**
     * 根据需求ID和协助方用户ID查询接单请求。
     */
    Optional<OrderRequestJpaEntity> findByDemandIdAndProviderId(Long demandId, Long providerId);

    /**
     * 检查指定需求下是否存在来自同一协助方的接单请求。
     */
    boolean existsByDemandIdAndProviderId(Long demandId, Long providerId);

    /**
     * 乐观锁更新接单请求状态和版本号。
     * 只有当当前版本号匹配时才更新，同时自动递增版本号。
     * 
     * @param requestId 请求ID
     * @param expectedStatus 期望的当前状态
     * @param newStatus 新状态
     * @param expectedVersion 期望的版本号
     * @return 更新的行数（0 表示版本冲突）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE OrderRequestJpaEntity r SET r.status = :newStatus, " +
           "r.version = r.version + 1, r.actedDate = CURRENT_TIMESTAMP " +
           "WHERE r.requestId = :requestId " +
           "AND r.status = :expectedStatus AND r.version = :expectedVersion")
    int updateRequestStatusWithVersion(@Param("requestId") Long requestId,
                                       @Param("expectedStatus") OrderRequestStatus expectedStatus,
                                       @Param("newStatus") OrderRequestStatus newStatus,
                                       @Param("expectedVersion") Long expectedVersion);
}
