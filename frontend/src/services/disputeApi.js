import { requestJson } from "./httpClient";

/**
 * 纠纷相关接口
 */
export const disputeApi = {
  /**
   * 发起纠纷投诉
   * @param {Object} data - { orderId, reason, images: [imageId1, ...] }
   */
  createDispute(data) {
    return requestJson("/api/disputes", {
      method: "POST",
      auth: true,
      body: data,
    });
  },

  /**
   * 查看纠纷详情
   */
  getDisputeDetail(disputeId) {
    return requestJson(`/api/disputes/${disputeId}`, {
      method: "GET",
      auth: true,
    });
  },

  /**
   * 查看订单关联的纠纷
   */
  getOrderByOrder(orderId) {
    return requestJson(`/api/orders/${orderId}/dispute`, {
      method: "GET",
      auth: true,
    });
  },

  /**
   * 获取纠纷列表
   * @param {Object} params - { scope: 'my' | 'all' }
   */
  getDisputeList(params) {
    const url = new URL("/api/disputes", window.location.origin);
    if (params) {
      Object.keys(params).forEach((key) =>
        url.searchParams.append(key, params[key]),
      );
    }
    return requestJson(url.pathname + url.search, {
      method: "GET",
      auth: true,
    });
  },

  /**
   * 公众投票
   * @param {Long} disputeId
   * @param {Object} data - { type: 'SUPPORT' | 'OPPOSE' }
   */
  voteDispute(disputeId, data) {
    return requestJson(`/api/disputes/${disputeId}/votes`, {
      method: "POST",
      auth: true,
      body: data,
    });
  },

  /**
   * 撤销投票
   * @param {Long} disputeId
   */
  revokeVote(disputeId) {
    return requestJson(`/api/disputes/${disputeId}/votes`, {
      method: "DELETE",
      auth: true,
    });
  },

  /**
   * 投诉方发起和解
   * @param {Long} disputeId
   */
  reconcileDispute(disputeId) {
    return requestJson(`/api/disputes/${disputeId}/reconcile`, {
      method: "POST",
      auth: true,
    });
  },

  /**
   * 投诉方撤回纠纷
   * @param {Long} disputeId
   */
  withdrawDispute(disputeId) {
    return requestJson(`/api/disputes/${disputeId}/withdraw`, {
      method: "POST",
      auth: true,
    });
  },
};
