import { requestJson } from "./httpClient";

/**
 * 订单接口（OrderController）。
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

/** @param {string|number} orderId 订单 ID */
export function getOrderDetail(orderId) {
  return requestJson(`/api/orders/${orderId}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} orderId 订单 ID */
export function completeOrder(orderId) {
  return requestJson(`/api/orders/${orderId}/complete`, {
    method: "PUT",
    auth: true,
  });
}

/** @param {string|number} orderId 订单 ID */
export function cancelOrder(orderId) {
  return requestJson(`/api/orders/${orderId}/cancel`, {
    method: "PUT",
    auth: true,
  });
}

/** @param {object} [params] 查询参数（角色/状态/分页） */
export function getMyOrders(params) {
  return requestJson(`/api/orders/me${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {object} payload 订单参数 */
export function createOrder(payload) {
  return requestJson("/api/orders", {
    method: "POST",
    auth: true,
    body: payload,
  });
}
