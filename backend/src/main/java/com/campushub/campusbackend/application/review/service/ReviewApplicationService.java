package com.campushub.campusbackend.application.review.service;

import com.campushub.campusbackend.application.review.dto.request.CreateReviewRequest;
import com.campushub.campusbackend.application.review.dto.request.UpdateReviewRequest;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.dto.response.ReviewItemResponse;
import java.util.List;

/**
 * 评价应用服务接口。
 */
public interface ReviewApplicationService {

    /**
     * 提交评价。
     *
     * @param currentUserId 当前用户ID（评价者）
     * @param request 评价请求
     * @return 创建结果
     */
    CreateReviewResponse createReview(Long currentUserId, CreateReviewRequest request);

    /**
     * 获取订单的评价列表。
     *
     * @param currentUserId 当前用户ID
     * @param orderId 订单ID
     * @return 评价列表（含互见逻辑）
     */
    List<ReviewItemResponse> getOrderReviews(Long currentUserId, Long orderId);

    /**
     * 修改评价。
     *
     * @param currentUserId 当前用户ID
     * @param reviewId 评价ID
     * @param request 修改请求
     */
    void updateReview(Long currentUserId, Long reviewId, UpdateReviewRequest request);

    /**
     * 删除评价（逻辑删除）。
     *
     * @param currentUserId 当前用户ID
     * @param reviewId 评价ID
     */
    void deleteReview(Long currentUserId, Long reviewId);
}
