package com.campushub.campusbackend.interfaces.order;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.CreateOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderDetailResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderPageResponse;
import com.campushub.campusbackend.application.order.service.OrderApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口。
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderApplicationService orderApplicationService;
    private final AuthContextService authContextService;

    public OrderController(OrderApplicationService orderApplicationService, AuthContextService authContextService) {
        this.orderApplicationService = orderApplicationService;
        this.authContextService = authContextService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<OrderPageResponse>> listMyOrders(
        @RequestParam(name = "role", required = false) String role,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        int safePage = page == null ? 1 : page;
        int safePageSize = pageSize == null ? 10 : pageSize;
        OrderPageResponse response = orderApplicationService.listMyOrders(currentUserId, role, status, safePage, safePageSize);
        return ResponseEntity.ok(ApiResponse.success("获取订单列表成功", response));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrderDetail(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        OrderDetailResponse response = orderApplicationService.getOrderDetail(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("获取订单详情成功", response));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(
        @RequestBody CreateOrderRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateOrderResponse response = orderApplicationService.createOrder(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("接单成功，已生成订单", response));
    }

    @PutMapping("/{orderId}/complete")
    public ResponseEntity<ApiResponse<Void>> completeOrder(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.completeOrder(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("确认完成成功", null));
    }

    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.cancelOrder(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("申请取消成功", null));
    }

    @PutMapping("/{orderId}/revoke-complete")
    public ResponseEntity<ApiResponse<Void>> revokeComplete(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.revokeComplete(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("撤销完成确认成功", null));
    }

    @PutMapping("/{orderId}/revoke-cancel")
    public ResponseEntity<ApiResponse<Void>> revokeCancel(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.revokeCancel(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("撤销取消申请成功", null));
    }

    @GetMapping("/pending-review-reminders")
    public ResponseEntity<ApiResponse<List<OrderDetailResponse>>> checkPendingReviewReminders(
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        List<OrderDetailResponse> reminders = orderApplicationService.checkPendingReviewReminders(currentUserId);
        return ResponseEntity.ok(ApiResponse.success("检查待评价提醒完成", reminders));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
