package com.campushub.campusbackend.repository.order;
import com.campushub.campusbackend.model.order.Order;
import com.campushub.campusbackend.model.order.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 订单领域仓储接口
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // 1. 根据需求 ID 查找订单
    Optional<Order> findByDemandId(Long demandId);

    // 2. 查找服务方 (接单人) 的所有订单
    List<Order> findByProviderId(Long providerId);

    // 3. 查找服务方特定状态的订单
    List<Order> findByProviderIdAndStatus(Long providerId, OrderStatus status);
}