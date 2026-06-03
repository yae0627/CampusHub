package com.campushub.campusbackend.interfaces.review;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.review.dto.request.CreateReviewRequest;
import com.campushub.campusbackend.application.review.dto.request.UpdateReviewRequest;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.dto.response.ReviewItemResponse;
import com.campushub.campusbackend.application.review.service.ReviewApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评价接口。
 */
@RestController
public class ReviewController {
    private final ReviewApplicationService reviewApplicationService;
    private final AuthContextService authContextService;

    public ReviewController(ReviewApplicationService reviewApplicationService, AuthContextService authContextService) {
        this.reviewApplicationService = reviewApplicationService;
        this.authContextService = authContextService;
    }

    @PostMapping("/api/reviews")
    public ResponseEntity<ApiResponse<CreateReviewResponse>> createReview(
        @RequestBody CreateReviewRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateReviewResponse response = reviewApplicationService.createReview(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("评价提交成功", response));
    }

    @GetMapping("/api/orders/{orderId}/reviews")
    public ResponseEntity<ApiResponse<List<ReviewItemResponse>>> getOrderReviews(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        List<ReviewItemResponse> response = reviewApplicationService.getOrderReviews(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("获取评价列表成功", response));
    }

    @PutMapping("/api/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<Void>> updateReview(
        @PathVariable Long reviewId,
        @RequestBody UpdateReviewRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        reviewApplicationService.updateReview(currentUserId, reviewId, request);
        return ResponseEntity.ok(ApiResponse.success("评价修改成功", null));
    }

    @DeleteMapping("/api/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
        @PathVariable Long reviewId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        reviewApplicationService.deleteReview(currentUserId, reviewId);
        return ResponseEntity.ok(ApiResponse.success("评价删除成功", null));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
