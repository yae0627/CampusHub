import { requestJson } from "./httpClient";

/**
 * 评价接口（ReviewController）。
 */

/** @param {object} payload 评价参数 */
export function createReview(payload) {
  return requestJson("/api/reviews", {
    method: "POST",
    auth: true,
    body: payload,
  });
}

/** @param {string|number} reviewId 评价 ID @param {object} payload 更新参数 */
export function updateReview(reviewId, payload) {
  return requestJson(`/api/reviews/${reviewId}`, {
    method: "PUT",
    auth: true,
    body: payload,
  });
}

/** @param {string|number} reviewId 评价 ID */
export function deleteReview(reviewId) {
  return requestJson(`/api/reviews/${reviewId}`, {
    method: "DELETE",
    auth: true,
  });
}

/** @param {string|number} orderId 订单 ID */
export function getOrderReviews(orderId) {
  return requestJson(`/api/orders/${orderId}/reviews`, {
    method: "GET",
    auth: true,
  });
}
