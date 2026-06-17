package com.campushub.campusbackend.application.order.service;

import com.campushub.campusbackend.application.order.dto.request.ApplyOrderRequest;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.ApplyOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.CreateOrderResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderDetailResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderPageResponse;
import com.campushub.campusbackend.application.order.dto.response.OrderRequestItemResponse;
import java.util.List;

/**
 * 订单应用服务接口。
 */
public interface OrderApplicationService {

    /**
     * 分页查询当前用户的订单列表。
     *
     * @param currentUserId 当前用户ID
     * @param role 角色筛选（publisher/taker），可为空
     * @param status 状态筛选，可为空
     * @param page 页码
     * @param pageSize 每页条数
     * @return 订单分页数据
     */
    OrderPageResponse listMyOrders(Long currentUserId, String role, String status, int page, int pageSize);

    /**
     * 获取订单详情。
     *
     * @param currentUserId 当前用户ID
     * @param orderId 订单ID
     * @return 订单详情
     */
    OrderDetailResponse getOrderDetail(Long currentUserId, Long orderId);

    /**
     * 直接创建订单（无需审批）。
     *
     * @param currentUserId 当前用户ID（接单方）
     * @param request 创建订单请求
     * @return 创建结果
     */
    CreateOrderResponse createOrder(Long currentUserId, CreateOrderRequest request);

    /**
     * 确认完成订单。
     *
     * @param currentUserId 当前用户ID
     * @param orderId 订单ID
     */
    void completeOrder(Long currentUserId, Long orderId);

    /**
     * 申请取消订单。
     *
     * @param currentUserId 当前用户ID
     * @param orderId 订单ID
     */
    void cancelOrder(Long currentUserId, Long orderId);

    /**
     * 申请接单（需审批）。
     *
     * @param currentUserId 当前用户ID（协助方）
     * @param request 申请接单请求
     * @return 申请结果
     */
    ApplyOrderResponse applyOrder(Long currentUserId, ApplyOrderRequest request);

    /**
     * 查询指定需求下的接单请求列表。
     *
     * @param currentUserId 当前用户ID
     * @param demandId 需求ID
     * @return 接单请求列表
     */
    List<OrderRequestItemResponse> listOrderRequestsByDemand(Long currentUserId, Long demandId);

    /**
     * 同意接单请求。
     *
     * @param currentUserId 当前用户ID（需求方）
     * @param requestId 请求ID
     */
    void approveOrderRequest(Long currentUserId, Long requestId);

    /**
     * 拒绝接单请求。
     *
     * @param currentUserId 当前用户ID（需求方）
     * @param requestId 请求ID
     */
    void rejectOrderRequest(Long currentUserId, Long requestId);

    /**
     * 撤回接单请求。
     *
     * @param currentUserId 当前用户ID（协助方）
     * @param requestId 请求ID
     */
    void cancelOrderRequest(Long currentUserId, Long requestId);

    /**
     * 撤销确认完成。
     *
     * @param currentUserId 当前用户ID
     * @param orderId 订单ID
     */
    void revokeComplete(Long currentUserId, Long orderId);

    /**
     * 撤销取消申请。
     *
     * @param currentUserId 当前用户ID
     * @param orderId 订单ID
     */
    void revokeCancel(Long currentUserId, Long orderId);

    /**
     * 检查当前用户是否有待评价的订单，并发布评价提醒事件。
     *
     * @param currentUserId 当前用户ID
     * @return 待评价订单的提醒列表（含截止时间）
     */
    List<OrderDetailResponse> checkPendingReviewReminders(Long currentUserId);
}
