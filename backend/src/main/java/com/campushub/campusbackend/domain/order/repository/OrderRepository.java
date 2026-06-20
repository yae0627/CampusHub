package com.campushub.campusbackend.domain.order.repository;

import com.campushub.campusbackend.domain.order.model.Order;
import java.util.List;
import java.util.Optional;

/**
 * 订单仓储接口。
 */
public interface OrderRepository {

    /**
     * 根据ID查询订单。
     *
     * @param orderId 订单ID
     * @return 订单实体，不存在时返回空
     */
    Optional<Order> findById(Long orderId);

    /**
     * 根据需求ID查询订单。
     *
     * @param demandId 需求ID
     * @return 订单实体（一个需求最多对应一个有效订单），不存在时返回空
     */
    Optional<Order> findByDemandId(Long demandId);

    /**
     * 分页查询指定用户参与的订单。
     *
     * @param userId 用户ID
     * @param asPublisher true 查询作为发布方的订单，false 查询作为接单方的订单，null 查询全部
     * @param status 订单状态过滤，可为空（不筛选）
     * @param page 页码，从1开始
     * @param pageSize 每页条数
     * @return 订单列表
     */
    List<Order> findByUserId(Long userId, Boolean asPublisher, String status, int page, int pageSize);

    /**
     * 统计指定用户参与的订单数量。
     *
     * @param userId 用户ID
     * @param asPublisher true 统计发布方订单，false 统计接单方订单，null 统计全部
     * @param status 订单状态过滤，可为空
     * @return 订单总数
     */
    long countByUserId(Long userId, Boolean asPublisher, String status);

    /**
     * 保存订单。
     *
     * @param order 订单实体
     */
    void save(Order order);

    /**
     * 根据ID删除订单。
     *
     * @param orderId 订单ID
     */
    void deleteById(Long orderId);

    /**
     * 检查订单是否存在。
     *
     * @param orderId 订单ID
     * @return true 表示存在
     */
    boolean existsById(Long orderId);

    /**
     * 检查指定需求是否已有关联订单。
     *
     * @param demandId 需求ID
     * @return true 表示已存在订单
     */
    boolean existsByDemandId(Long demandId);

    /**
     * 查询用户在待评价状态下尚未评价的订单。
     *
     * @param userId 用户ID
     * @return 待评价且该用户未评价的订单列表
     */
    List<Order> findPendingReviewByUserId(Long userId);

    /**
     * 查询所有已过期的待评价订单（pendingReviewDate + 48h < now）。
     *
     * @return 过期的待评价订单列表
     */
    List<Order> findExpiredPendingReviews();

    /**
     * 批量根据ID查询订单。
     *
     * @param orderIds 订单ID列表
     * @return 订单列表
     */
    List<Order> findAllByIds(List<Long> orderIds);

    /**
     * 统计指定用户参与的活跃订单数（IN_PROGRESS 或 PENDING_REVIEW）。
     *
     * @param userId 用户ID
     * @return 活跃订单数
     */
    int countActiveByPartyId(Long userId);
}
