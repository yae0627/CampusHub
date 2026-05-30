package com.campushub.campusbackend.domain.dispute.repository;

import com.campushub.campusbackend.domain.dispute.model.Dispute;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 纠纷仓储接口，定义纠纷的持久化契约。
 */
public interface DisputeRepository {

    /**
     * 按 ID 查询纠纷。
     *
     * @param disputeId 纠纷 ID
     * @return 纠纷对象，不存在时返回空
     */
    Optional<Dispute> findById(Long disputeId);

    /**
     * 按订单 ID 查询纠纷。
     *
     * @param orderId 订单 ID
     * @return 纠纷对象，不存在时返回空
     */
    Optional<Dispute> findByOrderId(Long orderId);

    /**
     * 检查订单是否已存在进行中的纠纷。
     *
     * @param orderId 订单 ID
     * @return true 表示已存在
     */
    boolean existsByOrderId(Long orderId);

    /**
     * 按用户 ID 分页查询其相关的纠纷（投诉人或被投诉人）。
     *
     * @param userId 用户 ID
     * @param pageable 分页参数
     * @return 分页结果
     */
    Page<Dispute> findByUserId(Long userId, Pageable pageable);

    /**
     * 分页查询所有纠纷。
     *
     * @param pageable 分页参数
     * @return 分页结果
     */
    Page<Dispute> findAll(Pageable pageable);

    /**
     * 保存纠纷。
     *
     * @param dispute 纠纷实体
     */
    void save(Dispute dispute);

    /**
     * 按 ID 删除纠纷。
     *
     * @param disputeId 纠纷 ID
     */
    void deleteById(Long disputeId);
}
