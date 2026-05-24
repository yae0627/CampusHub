import { requestJson } from "./httpClient";

/**
 * 评论接口（CommentController）。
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

/** @param {object} payload 评论/回复参数 */
export function createComment(payload) {
  return requestJson("/api/comments", {
    method: "POST",
    auth: true,
    body: payload,
  });
}

/** @param {object} [params] 查询参数（targetType/targetId/page/size 等） */
export function getComments(params) {
  return requestJson(`/api/comments${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} commentId 评论 ID */
export function likeComment(commentId) {
  return requestJson(`/api/comments/${commentId}/like`, {
    method: "POST",
    auth: true,
  });
}

/** @param {string|number} commentId 评论 ID */
export function unlikeComment(commentId) {
  return requestJson(`/api/comments/${commentId}/like`, {
    method: "DELETE",
    auth: true,
  });
}

/** @param {string|number} commentId 评论 ID */
export function deleteComment(commentId) {
  return requestJson(`/api/comments/${commentId}`, {
    method: "DELETE",
    auth: true,
  });
}
