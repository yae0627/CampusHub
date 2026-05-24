import { requestJson } from "./httpClient";

/**
 * 接单请求接口（OrderRequestController）。
 */

/** @param {object} payload 接单请求参数 */
export function createOrderRequest(payload) {
  return requestJson("/api/order-requests", {
    method: "POST",
    auth: true,
    body: payload,
  });
}

/** @param {string|number} demandId 需求 ID */
export function getOrderRequestsByDemand(demandId) {
  return requestJson(`/api/demands/${demandId}/order-requests`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} requestId 请求 ID */
export function approveOrderRequest(requestId) {
  return requestJson(`/api/order-requests/${requestId}/approve`, {
    method: "POST",
    auth: true,
  });
}

/** @param {string|number} requestId 请求 ID */
export function rejectOrderRequest(requestId) {
  return requestJson(`/api/order-requests/${requestId}/reject`, {
    method: "POST",
    auth: true,
  });
}

/** @param {string|number} requestId 请求 ID */
export function cancelOrderRequest(requestId) {
  return requestJson(`/api/order-requests/${requestId}/cancel`, {
    method: "POST",
    auth: true,
  });
}
