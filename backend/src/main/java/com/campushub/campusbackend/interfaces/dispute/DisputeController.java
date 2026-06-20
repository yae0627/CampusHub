package com.campushub.campusbackend.interfaces.dispute;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.dispute.dto.request.AdjudicateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.VoteDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.response.AdjudicateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.CreateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputeDetailResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputePageResponse;
import com.campushub.campusbackend.application.dispute.dto.response.VoteDisputeResponse;
import com.campushub.campusbackend.application.dispute.service.DisputeApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 纠纷接口。
 */
@RestController
@RequestMapping("/api")
public class DisputeController {

    private final DisputeApplicationService disputeApplicationService;
    private final AuthContextService authContextService;

    public DisputeController(DisputeApplicationService disputeApplicationService,
                              AuthContextService authContextService) {
        this.disputeApplicationService = disputeApplicationService;
        this.authContextService = authContextService;
    }

    /**
     * 发起纠纷投诉。
     */
    @PostMapping("/disputes")
    public ResponseEntity<ApiResponse<CreateDisputeResponse>> createDispute(
        @RequestBody CreateDisputeRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateDisputeResponse response = disputeApplicationService.createDispute(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("纠纷提交成功", response));
    }

    /**
     * 查看纠纷详情。
     */
    @GetMapping("/disputes/{disputeId}")
    public ResponseEntity<ApiResponse<DisputeDetailResponse>> getDisputeDetail(
        @PathVariable Long disputeId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        DisputeDetailResponse response = disputeApplicationService.getDisputeDetail(currentUserId, disputeId);
        return ResponseEntity.ok(ApiResponse.success("获取纠纷详情成功", response));
    }

    /**
     * 查看订单关联的纠纷。
     */
    @GetMapping("/orders/{orderId}/dispute")
    public ResponseEntity<ApiResponse<DisputeDetailResponse>> getDisputeByOrder(
        @PathVariable Long orderId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        DisputeDetailResponse response = disputeApplicationService.getDisputeByOrder(currentUserId, orderId);
        return ResponseEntity.ok(ApiResponse.success("获取纠纷详情成功", response));
    }

    /**
     * 获取纠纷列表。
     */
    @GetMapping("/disputes")
    public ResponseEntity<ApiResponse<DisputePageResponse>> listDisputes(
        @RequestParam(name = "scope") String scope,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        int safePage = page == null ? 1 : page;
        int safePageSize = pageSize == null ? 10 : pageSize;
        DisputePageResponse response = disputeApplicationService.listDisputes(
            currentUserId, scope, safePage, safePageSize);
        return ResponseEntity.ok(ApiResponse.success("获取纠纷列表成功", response));
    }

    /**
     * 公众投票。
     */
    @PostMapping("/disputes/{disputeId}/votes")
    public ResponseEntity<ApiResponse<VoteDisputeResponse>> voteDispute(
        @PathVariable Long disputeId,
        @RequestBody VoteDisputeRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        VoteDisputeResponse response = disputeApplicationService.voteDispute(currentUserId, disputeId, request);
        return ResponseEntity.ok(ApiResponse.success("投票成功", response));
    }

    /**
     * 撤销投票。
     */
    @DeleteMapping("/disputes/{disputeId}/votes")
    public ResponseEntity<ApiResponse<VoteDisputeResponse>> revokeVote(
        @PathVariable Long disputeId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        VoteDisputeResponse response = disputeApplicationService.revokeVote(currentUserId, disputeId);
        return ResponseEntity.ok(ApiResponse.success("撤销投票成功", response));
    }

    /**
     * 投诉方发起和解。
     */
    @PostMapping("/disputes/{disputeId}/reconcile")
    public ResponseEntity<ApiResponse<AdjudicateDisputeResponse>> reconcileDispute(
        @PathVariable Long disputeId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        AdjudicateDisputeResponse response = disputeApplicationService.reconcileDispute(currentUserId, disputeId);
        return ResponseEntity.ok(ApiResponse.success("纠纷已和解", response));
    }

    /**
     * 投诉方撤回纠纷。
     */
    @PostMapping("/disputes/{disputeId}/withdraw")
    public ResponseEntity<ApiResponse<AdjudicateDisputeResponse>> withdrawDispute(
        @PathVariable Long disputeId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        AdjudicateDisputeResponse response = disputeApplicationService.withdrawDispute(currentUserId, disputeId);
        return ResponseEntity.ok(ApiResponse.success("纠纷已撤回", response));
    }

    // ===== 管理员接口 =====

    /**
     * 管理员获取纠纷列表。
     */
    @GetMapping("/admin/disputes")
    public ResponseEntity<ApiResponse<DisputePageResponse>> listDisputesByAdmin(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        int safePage = page == null ? 1 : page;
        int safePageSize = pageSize == null ? 20 : pageSize;
        DisputePageResponse response = disputeApplicationService.listDisputesByAdmin(status, safePage, safePageSize, adminId);
        return ResponseEntity.ok(ApiResponse.success("获取纠纷列表成功", response));
    }

    /**
     * 管理员查看纠纷详情。
     */
    @GetMapping("/admin/disputes/{disputeId}")
    public ResponseEntity<ApiResponse<DisputeDetailResponse>> getDisputeDetailByAdmin(
        @PathVariable Long disputeId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        DisputeDetailResponse response = disputeApplicationService.getDisputeDetailByAdmin(disputeId, adminId);
        return ResponseEntity.ok(ApiResponse.success("获取纠纷详情成功", response));
    }

    /**
     * 管理员裁定纠纷。
     */
    @PostMapping("/admin/disputes/{disputeId}/adjudicate")
    public ResponseEntity<ApiResponse<AdjudicateDisputeResponse>> adjudicateDispute(
        @PathVariable Long disputeId,
        @RequestBody AdjudicateDisputeRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        AdjudicateDisputeResponse response = disputeApplicationService.adjudicateDispute(disputeId, request, adminId);
        return ResponseEntity.ok(ApiResponse.success("裁定完成", response));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
