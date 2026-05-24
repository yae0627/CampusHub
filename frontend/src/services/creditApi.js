import { requestJson } from "./httpClient";

/**
 * 信用接口（CreditController）。
 */

function toQueryString(params = {}) {
  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      query.append(key, String(value));
    }
  });

  const text = query.toString();
  return text ? `?${text}` : "";
}

export function getMyCredit() {
  return requestJson("/api/credits/me", {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} userId 用户 ID */
export function getUserCredit(userId) {
  return requestJson(`/api/credits/${userId}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} userId 用户 ID @param {object} [params] 分页参数 */
export function getUserCreditRecords(userId, params) {
  return requestJson(`/api/credits/${userId}/records${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}
