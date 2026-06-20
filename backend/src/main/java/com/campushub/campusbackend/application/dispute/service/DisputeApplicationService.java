package com.campushub.campusbackend.application.dispute.service;

import com.campushub.campusbackend.application.dispute.dto.request.AdjudicateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.request.VoteDisputeRequest;
import com.campushub.campusbackend.application.dispute.dto.response.AdjudicateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.CreateDisputeResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputeDetailResponse;
import com.campushub.campusbackend.application.dispute.dto.response.DisputePageResponse;
import com.campushub.campusbackend.application.dispute.dto.response.VoteDisputeResponse;

/**
 * 纠纷应用服务接口。
 */
public interface DisputeApplicationService {

    /**
     * 发起纠纷投诉。
     *
     * @param currentUserId 当前用户 ID（投诉人）
     * @param request 纠纷请求
     * @return 创建结果
     */
    CreateDisputeResponse createDispute(Long currentUserId, CreateDisputeRequest request);

    /**
     * 查看纠纷详情。
     *
     * @param currentUserId 当前用户 ID
     * @param disputeId 纠纷 ID
     * @return 纠纷详情（含当前用户投票状态）
     */
    DisputeDetailResponse getDisputeDetail(Long currentUserId, Long disputeId);

    /**
     * 查看订单关联的纠纷。
     *
     * @param currentUserId 当前用户 ID
     * @param orderId 订单 ID
     * @return 纠纷详情，不存在时返回 null
     */
    DisputeDetailResponse getDisputeByOrder(Long currentUserId, Long orderId);

    /**
     * 分页查询纠纷列表。
     *
     * @param currentUserId 当前用户 ID
     * @param scope "my" 或 "all"
     * @param page 页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    DisputePageResponse listDisputes(Long currentUserId, String scope, int page, int pageSize);

    /**
     * 公众投票。
     *
     * @param currentUserId 当前用户 ID
     * @param disputeId 纠纷 ID
     * @param request 投票请求
     * @return 投票结果
     */
    VoteDisputeResponse voteDispute(Long currentUserId, Long disputeId, VoteDisputeRequest request);

    /**
     * 撤销投票。
     *
     * @param currentUserId 当前用户 ID
     * @param disputeId 纠纷 ID
     * @return 撤销后的投票状态
     */
    VoteDisputeResponse revokeVote(Long currentUserId, Long disputeId);

    /**
     * 管理员分页查询纠纷列表。
     *
     * @param status   纠纷状态筛选
     * @param page     页码
     * @param pageSize 每页条数
     * @param adminId  管理员ID
     * @return 分页结果
     */
    DisputePageResponse listDisputesByAdmin(String status, int page, int pageSize, Long adminId);

    /**
     * 管理员查看纠纷详情（不含 myVote）。
     *
     * @param disputeId 纠纷ID
     * @param adminId   管理员ID
     * @return 纠纷详情
     */
    DisputeDetailResponse getDisputeDetailByAdmin(Long disputeId, Long adminId);

    /**
     * 管理员裁定纠纷。
     *
     * @param disputeId 纠纷ID
     * @param request   裁定请求
     * @param adminId   管理员ID
     * @return 裁定结果
     */
    AdjudicateDisputeResponse adjudicateDispute(Long disputeId, AdjudicateDisputeRequest request, Long adminId);

    /**
     * 投诉方发起和解，直接结束纠纷（跳过管理员审查），不对信用分操作。
     *
     * @param currentUserId 当前用户 ID（必须是投诉方）
     * @param disputeId 纠纷 ID
     * @return 裁定结果
     */
    AdjudicateDisputeResponse reconcileDispute(Long currentUserId, Long disputeId);

    /**
     * 投诉方撤回纠纷，直接关闭纠纷。
     *
     * @param currentUserId 当前用户 ID（必须是投诉方）
     * @param disputeId 纠纷 ID
     * @return 裁定结果
     */
    AdjudicateDisputeResponse withdrawDispute(Long currentUserId, Long disputeId);
}
