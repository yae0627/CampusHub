package com.campushub.campusbackend.interfaces.order;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.order.dto.request.ApplyOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.ApplyOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderRequestItemResponse;
import com.campushub.campusbackend.application.order.service.OrderApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * 接单请求接口。
 */
@RestController
public class OrderRequestController {
    private final OrderApplicationService orderApplicationService;
    private final AuthContextService authContextService;

    public OrderRequestController(OrderApplicationService orderApplicationService, AuthContextService authContextService) {
        this.orderApplicationService = orderApplicationService;
        this.authContextService = authContextService;
    }

    @PostMapping("/api/order-requests")
    public ResponseEntity<ApiResponse<ApplyOrderResponse>> applyOrder(
        @RequestBody ApplyOrderRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        ApplyOrderResponse response = orderApplicationService.applyOrder(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("已发送接单请求，请等待发布方确认", response));
    }

    @GetMapping("/api/demands/{demandId}/order-requests")
    public ResponseEntity<ApiResponse<List<OrderRequestItemResponse>>> listOrderRequestsByDemand(
        @PathVariable Long demandId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        List<OrderRequestItemResponse> response = orderApplicationService.listOrderRequestsByDemand(currentUserId, demandId);
        return ResponseEntity.ok(ApiResponse.success("获取接单请求列表成功", response));
    }

    @PostMapping("/api/order-requests/{requestId}/approve")
    public ResponseEntity<ApiResponse<Void>> approveOrderRequest(
        @PathVariable Long requestId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.approveOrderRequest(currentUserId, requestId);
        return ResponseEntity.ok(ApiResponse.success("已同意接单，订单已创建", null));
    }

    @PostMapping("/api/order-requests/{requestId}/reject")
    public ResponseEntity<ApiResponse<Void>> rejectOrderRequest(
        @PathVariable Long requestId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.rejectOrderRequest(currentUserId, requestId);
        return ResponseEntity.ok(ApiResponse.success("已拒绝该请求", null));
    }

    @PostMapping("/api/order-requests/{requestId}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancelOrderRequest(
        @PathVariable Long requestId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        orderApplicationService.cancelOrderRequest(currentUserId, requestId);
        return ResponseEntity.ok(ApiResponse.success("已取消接单请求", null));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
