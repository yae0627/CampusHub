package com.campushub.campusbackend.service.order;

import com.campushub.campusbackend.exception.BusinessException;
import com.campushub.campusbackend.model.order.Order;
import com.campushub.campusbackend.model.order.OrderStatus;
import com.campushub.campusbackend.repository.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    // 💡 升级：直接由 Spring 容器容器托管并注入我们刚才自定义的线程池
    private final ScheduledExecutorService orderTimeoutScheduler;
    /**
     * 核心业务 1：服务方（同学B）申请接单
     * 状态流转：CREATED -> PENDING_ACCEPT
     */
    @Transactional
    public Order applyToAcceptOrder(Long orderId) {
        Long currentUserId = getCurrentMockUserId();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "申请接单失败：该订单在系统中不存在"));

        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BusinessException(400, "该需求已被其他同学抢先接单啦！");
        }

        order.setProviderId(currentUserId);
        order.setStatus(OrderStatus.PENDING_ACCEPT);
        order.setUpdateTime(LocalDateTime.now());
        Order savedOrder = orderRepository.save(order);

        log.info("同学 {} 成功申请接单，订单 {} 进入待确认阶段。启动【15秒超时自动取消】炸弹！", currentUserId, orderId);

        // 🚀 升级：改用我们自定义名字的线程池来调度
        orderTimeoutScheduler.schedule(() -> {
            try {
                this.handleTimeoutCancel(orderId);
            } catch (Exception e) {
                log.error("执行订单 {} 超时取消任务时发生崩溃", orderId, e);
            }
        }, 15, TimeUnit.SECONDS);

        return savedOrder;
    }

    /**
     * 💡 异步超时熔断处理器（由后台守护线程调用）
     */
    public void handleTimeoutCancel(Long orderId) {
        // 新开一个会话查出最新的订单状态
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) return;

        // 平台治理核心：如果 15秒过去了，订单依然卡在 PENDING_ACCEPT（雇主没确认），则强制熔断！
        if (order.getStatus() == OrderStatus.PENDING_ACCEPT) {
            log.warn("【平台治理熔断】检测到订单 {} 超过 15 秒未被雇主确认，系统强行将其回滚取消！", orderId);

            order.setStatus(OrderStatus.CANCELED);
            order.setProviderId(0L); // 释放接单人
            order.setUpdateTime(LocalDateTime.now());
            orderRepository.save(order);
        } else {
            // 如果在这 15秒内，雇主已经点了确认（状态变为了 IN_PROGRESS），取消超时熔断
            log.info("【安全防御】检测到订单 {} 状态已流转为 {}，取消超时自动取消。", orderId, order.getStatus());
        }
    }

    /**
     * 核心业务 2：需求方（同学A）确认接单人
     * 状态流转：PENDING_ACCEPT -> IN_PROGRESS
     */
    @Transactional
    public Order acceptProvider(Long orderId) {
        Long currentUserId = getCurrentMockUserId();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "确认接单失败：该订单在系统中不存在"));

        if (order.getStatus() != OrderStatus.PENDING_ACCEPT) {
            log.warn("订单 {} 当前状态为 {}，无法确认接单人", orderId, order.getStatus());
            throw new BusinessException(400, "当前订单状态不是待确认状态，无法确认接单人");
        }

        order.setStatus(OrderStatus.IN_PROGRESS);
        order.setUpdateTime(LocalDateTime.now());

        log.info("需求方 {} 确认了订单 {}，交易正式进入【进行中】阶段", currentUserId, orderId);
        return orderRepository.save(order);
    }

    /**
     * 核心业务 3：需求方确认验收并完结订单
     * 状态流转：IN_PROGRESS -> COMPLETED
     */
    @Transactional
    public Order completeOrder(Long orderId) {
        Long currentUserId = getCurrentMockUserId();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "结算失败：该订单在系统中不存在"));

        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            log.warn("订单 {} 当前状态为 {}，无法办理完结结算", orderId, order.getStatus());
            throw new BusinessException(400, "当前订单不在进行中状态，无法完结");
        }

        order.setStatus(OrderStatus.COMPLETED);
        order.setUpdateTime(LocalDateTime.now());

        log.info("用户 {} 确认订单 {} 已完美交付，资金开始结算", currentUserId, orderId);
        return orderRepository.save(order);
    }

    /**
     * 核心业务 4：取消订单
     * 状态流转：CREATED -> CANCELED
     */
    @Transactional
    public Order cancelOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "取消失败：该订单在系统中不存在"));

        // 治理严谨性：只有处于刚创建还没人接单的状态，才允许直接取消
        if (order.getStatus() != OrderStatus.CREATED) {
            log.warn("订单 {} 状态为 {}，已被处理，无法直接取消", orderId, order.getStatus());
            throw new BusinessException(400, "订单已被同学接单处理，无法直接取消，请走申诉链路");
        }

        order.setStatus(OrderStatus.CANCELED);
        order.setUpdateTime(LocalDateTime.now());
        log.info("订单 {} 已被发布者成功取消", orderId);

        return orderRepository.save(order);
    }

    private Long getCurrentMockUserId() {
        return 1001L;
    }
}