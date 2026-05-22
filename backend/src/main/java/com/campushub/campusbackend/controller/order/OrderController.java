package com.campushub.campusbackend.controller.order;

import com.campushub.campusbackend.common.Result;
import com.campushub.campusbackend.model.order.Order;
import com.campushub.campusbackend.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 瘦身后的订单 API 接口（完全剥离 try-catch）
 */
@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/{orderId}/accept")
    public Result<Order> acceptOrder(@PathVariable Long orderId) {
        log.info("收到前端请求：用户申请接单，订单ID为 {}", orderId);
        // 裸奔！有异常直接往上抛
        Order updatedOrder = orderService.applyToAcceptOrder(orderId);
        return Result.success(updatedOrder);
    }

    @PostMapping("/{orderId}/confirm")
    public Result<Order> confirmProvider(@PathVariable Long orderId) {
        log.info("收到前端请求：需求方确认接单人，订单ID为 {}", orderId);
        Order updatedOrder = orderService.acceptProvider(orderId);
        return Result.success(updatedOrder);
    }

    @PostMapping("/{orderId}/complete")
    public Result<Order> completeOrder(@PathVariable Long orderId) {
        log.info("收到前端请求：确认验收并结算订单，订单ID为 {}", orderId);
        Order updatedOrder = orderService.completeOrder(orderId);
        return Result.success(updatedOrder);
    }
    @PostMapping("/{orderId}/cancel")
    public Result<Order> cancelOrder(@PathVariable Long orderId) {
        log.info("收到前端请求：取消订单，订单ID为 {}", orderId);
        Order updatedOrder = orderService.cancelOrder(orderId);
        return Result.success(updatedOrder);
    }
}