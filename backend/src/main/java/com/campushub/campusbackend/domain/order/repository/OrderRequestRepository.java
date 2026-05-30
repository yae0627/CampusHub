package com.campushub.campusbackend.domain.order.repository;

import com.campushub.campusbackend.domain.order.model.OrderRequest;
import java.util.List;
import java.util.Optional;

/**
 * 接单请求仓储接口。
 */
public interface OrderRequestRepository {

    /**
     * 根据ID查询接单请求。
     *
     * @param requestId 请求ID
     * @return 接单请求实体，不存在时返回空
     */
    Optional<OrderRequest> findById(Long requestId);

    /**
     * 查询指定需求下的所有接单请求。
     *
     * @param demandId 需求ID
     * @return 接单请求列表
     */
    List<OrderRequest> findByDemandId(Long demandId);

    /**
     * 根据需求ID和协助方用户ID查询接单请求。
     *
     * @param demandId 需求ID
     * @param providerId 协助方用户ID
     * @return 接单请求实体，不存在时返回空
     */
    Optional<OrderRequest> findByDemandIdAndProviderId(Long demandId, Long providerId);

    /**
     * 保存接单请求。
     *
     * @param orderRequest 接单请求实体
     */
    void save(OrderRequest orderRequest);

    /**
     * 根据ID删除接单请求。
     *
     * @param requestId 请求ID
     */
    void deleteById(Long requestId);

    /**
     * 检查指定需求下是否存在来自同一协助方的接单请求。
     *
     * @param demandId 需求ID
     * @param providerId 协助方用户ID
     * @return true 表示已存在请求
     */
    boolean existsByDemandIdAndProviderId(Long demandId, Long providerId);

    /**
     * 使用乐观锁原子性更新接单请求状态。
     * 仅当版本号匹配时才更新状态，防止并发冲突。
     *
     * @param requestId 请求ID
     * @param expectedStatus 期望的当前状态
     * @param newStatus 新状态
     * @param expectedVersion 期望的版本号
     * @return 更新的行数（0 表示版本冲突，1 表示成功）
     */
    int updateRequestStatusWithVersion(Long requestId,
                                       com.campushub.campusbackend.domain.order.enums.OrderRequestStatus expectedStatus,
                                       com.campushub.campusbackend.domain.order.enums.OrderRequestStatus newStatus,
                                       Long expectedVersion);
}
