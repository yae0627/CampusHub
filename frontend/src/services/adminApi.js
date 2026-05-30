import { requestJson } from "./httpClient";

/**
 * 管理员接口
 * 涵盖用户管理、纠纷裁定、举报处理等功能
 */

// ===== 用户管理 =====

/** @param {object} [params] 用户列表查询参数 */
export function getUserList(params = {}) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      query.append(key, String(value));
    }
  });
  const queryStr = query.toString() ? `?${query.toString()}` : "";

  return requestJson(`/api/admin/users${queryStr}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string} userId 用户ID */
export function getUserDetail(userId) {
  return requestJson(`/api/admin/users/${userId}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 更新用户状态（启用/禁用）
 * @param {string} userId 用户ID
 * @param {string} action 操作类型: 'ban' | 'unban' | 'restrict' | 'unrestrict'
 */
export function updateUserStatus(userId, action) {
  return requestJson(`/api/admin/users/${userId}/status`, {
    method: "PATCH",
    auth: true,
    body: { action },
  });
}

// ===== 纠纷管理 =====

/** @param {object} [params] 纠纷列表查询参数 */
export function getDisputeList(params = {}) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      query.append(key, String(value));
    }
  });
  const queryStr = query.toString() ? `?${query.toString()}` : "";

  return requestJson(`/api/admin/disputes${queryStr}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string} disputeId 纠纷ID */
export function getDisputeDetail(disputeId) {
  return requestJson(`/api/admin/disputes/${disputeId}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 裁定纠纷
 * @param {string} disputeId 纠纷ID
 * @param {string} decision 裁定结果: 'EXECUTE' | 'REJECT'
 * @param {string} [reason] 裁定理由
 */
export function adjudicateDispute(disputeId, decision, reason) {
  return requestJson(`/api/admin/disputes/${disputeId}/adjudicate`, {
    method: "POST",
    auth: true,
    body: { decision, reason },
  });
}

// ===== 举报管理 =====

/** @param {object} [params] 举报列表查询参数 */
export function getReportList(params = {}) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      query.append(key, String(value));
    }
  });
  const queryStr = query.toString() ? `?${query.toString()}` : "";

  return requestJson(`/api/admin/reports${queryStr}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string} reportId 举报ID */
export function getReportDetail(reportId) {
  return requestJson(`/api/admin/reports/${reportId}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 裁定举报
 * @param {string} reportId 举报ID
 * @param {string} decision 裁定结果: 'EXECUTE' | 'REJECT'
 * @param {string} [reason] 裁定理由
 */
export function adjudicateReport(reportId, decision, reason) {
  return requestJson(`/api/admin/reports/${reportId}/adjudicate`, {
    method: "POST",
    auth: true,
    body: { decision, reason },
  });
}
