import { requestJson } from "./httpClient";

/**
 * 内容接口（ContentController）
 * 覆盖需求、资讯、收藏、点赞相关接口。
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

/** @param {object} payload 需求发布参数 */
export function createDemand(payload) {
  return requestJson("/api/contents/demands", {
    method: "POST",
    auth: true,
    body: payload,
  });
}

/** @param {object} payload 资讯发布参数 */
export function createInformation(payload) {
  return requestJson("/api/contents/information", {
    method: "POST",
    auth: true,
    body: payload,
  });
}

/** @param {object} [params] 需求列表查询参数 */
export function getDemandsList(params) {
  return requestJson(`/api/contents/demands${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {object} [params] 资讯列表查询参数 */
export function getInformationList(params) {
  return requestJson(`/api/contents/information${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} contentId 需求内容 ID */
export function getDemandDetail(contentId) {
  return requestJson(`/api/contents/demands/${contentId}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} contentId 需求内容 ID */
export function deleteDemand(contentId) {
  return requestJson(`/api/contents/demands/${contentId}`, {
    method: "DELETE",
    auth: true,
  });
}

/** @param {string|number} contentId 资讯内容 ID */
export function getInformationDetail(contentId) {
  return requestJson(`/api/contents/information/${contentId}`, {
    method: "GET",
    auth: true,
  });
}

/** @param {string|number} contentId 资讯内容 ID */
export function deleteInformation(contentId) {
  return requestJson(`/api/contents/information/${contentId}`, {
    method: "DELETE",
    auth: true,
  });
}

/** @param {string|number} contentId 内容 ID */
export function addFavorite(contentId) {
  return requestJson(`/api/contents/${contentId}/favorites`, {
    method: "POST",
    auth: true,
  });
}

/** @param {string|number} contentId 内容 ID */
export function removeFavorite(contentId) {
  return requestJson(`/api/contents/${contentId}/favorites`, {
    method: "DELETE",
    auth: true,
  });
}

/** @param {string|number} contentId 资讯内容 ID */
export function likeInformation(contentId) {
  return requestJson(`/api/contents/information/${contentId}/likes`, {
    method: "POST",
    auth: true,
  });
}

/** @param {string|number} contentId 资讯内容 ID */
export function unlikeInformation(contentId) {
  return requestJson(`/api/contents/information/${contentId}/likes`, {
    method: "DELETE",
    auth: true,
  });
}
