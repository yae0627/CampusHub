import { getCurrentUser, requestJson } from "./httpClient";
import { toChineseCampus, toEnglishCampus } from "../utils/campusConverter";
import { toChineseIdentity } from "../utils/identityConverter";

/**
 * 用户接口（UserController）
 * - GET /api/users/me
 * - GET /api/users/{userId}
 * - PUT /api/users/{userId}/profile
 * - PUT /api/users/{userId}/password
 * - DELETE /api/users/{userId}
 * - GET /api/users/favorites
 */

function resolveCurrentUserId(fallbackUserId) {
  if (
    fallbackUserId &&
    fallbackUserId !== "current" &&
    fallbackUserId !== "self"
  ) {
    return fallbackUserId;
  }

  const user = getCurrentUser();

  return user?.userId ?? user?.id ?? user?.user_id ?? null;
}

/**
 * 获取当前用户信息
 * @returns {Promise<any>}
 */
export async function getUserMe() {
  return requestJson("/api/users/me", {
    method: "GET",
    auth: true,
  });
}

/**
 * 获取指定用户信息
 * @param {string|number} userId 用户 ID
 * @returns {Promise<any>}
 */
export async function getUserById(userId) {
  return requestJson(`/api/users/${userId}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 修改个人资料
 * @param {string|number} userId 用户 ID
 * @param {{nickname?:string,campus?:string,email?:string,avatarUrl?:string}} payload 资料参数
 * @returns {Promise<any>}
 */
export async function updateUserProfile(userId, payload) {
  return requestJson(`/api/users/${userId}/profile`, {
    method: "PUT",
    auth: true,
    body: payload,
  });
}

/**
 * 修改“当前登录用户”的个人资料。
 * 若未显式传入 userId，则尝试从 campushub_user 推断。
 * @param {{nickname?:string,campus?:string,email?:string,avatarUrl?:string}} payload 资料参数
 * @param {string|number} [userId] 可选用户 ID
 * @returns {Promise<any>}
 */
export async function updateProfile(payload, userId) {
  const id = resolveCurrentUserId(userId);

  if (!id) {
    throw new Error("缺少 userId，无法更新个人资料。请先登录后重试。");
  }

  return updateUserProfile(id, payload);
}

/**
 * 修改密码
 * @param {string|number} userId 用户 ID
 * @param {{currentPassword:string,newPassword:string,confirmNewPassword:string}} payload 密码参数
 * @returns {Promise<any>}
 */
export async function changeUserPassword(userId, payload) {
  return requestJson(`/api/users/${userId}/password`, {
    method: "PUT",
    auth: true,
    body: payload,
  });
}

/**
 * 修改“当前登录用户”密码。
 * 若未显式传入 userId，则尝试从 campushub_user 推断。
 * @param {{currentPassword:string,newPassword:string,confirmNewPassword:string}} payload 密码参数
 * @param {string|number} [userId] 可选用户 ID
 * @returns {Promise<any>}
 */
export async function changePassword(payload, userId) {
  const id = resolveCurrentUserId(userId);

  if (!id) {
    throw new Error("缺少 userId，无法修改密码。请先登录后重试。");
  }

  return changeUserPassword(id, payload);
}

/**
 * 注销账号
 * @param {string|number} userId 用户 ID
 * @returns {Promise<any>}
 */
export async function deactivateUser(userId) {
  return requestJson(`/api/users/${userId}`, {
    method: "DELETE",
    auth: true,
  });
}

/**
 * 注销“当前登录用户”。
 * 若未显式传入 userId，则尝试从 campushub_user 推断。
 * @param {string|number} [userId] 可选用户 ID
 * @returns {Promise<any>}
 */
export async function deactivateAccount(userId) {
  const id = resolveCurrentUserId(userId);

  if (!id) {
    throw new Error("缺少 userId，无法注销账号。请先登录后重试。");
  }

  return deactivateUser(id);
}

/**
 * 获取当前用户收藏列表。
 * @returns {Promise<any>}
 */
export async function getMyFavorites() {
  return requestJson("/api/users/favorites", {
    method: "GET",
    auth: true,
  });
}

/**
 * 获取用户个人空间的完整资料
 * @param {string|number} userId 用户 ID
 * @returns {Promise<{userId: string, nickname: string, identity: string, credit: number, email: string, campus: string}>}
 */
export async function getUserProfile(userId) {
  const id = resolveCurrentUserId(userId);
  if (!id) {
    throw new Error("无法获取用户信息。请先登录后重试。");
  }
  const response = await getUserById(id);
  const user = response.data;
  return {
    userId: user.userId || user.id,
    nickname: user.nickname,
    identity: toChineseIdentity(user.identity) || "普通用户",
    credit: user.creditScore || user.credit || 0,
    email: user.email || "",
    campus: toChineseCampus(user.campus) || "",
  };
}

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

/**
 * 获取指定用户发布的需求列表
 * @param {string|number} userId 用户 ID
 * @param {object} [params] 查询参数（分页、排序等）
 * @returns {Promise<Array>}
 */
export async function getUserDemands(userId, params = {}) {
  const id = resolveCurrentUserId(userId);
  if (!id) {
    throw new Error("无法获取用户需求列表。请先登录后重试。");
  }
  return requestJson(`/api/users/${id}/demands${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 获取指定用户发布的信息/咨询列表
 * @param {string|number} userId 用户 ID
 * @param {object} [params] 查询参数（分页、排序等）
 * @returns {Promise<Array>}
 */
export async function getUserInformation(userId, params = {}) {
  const id = resolveCurrentUserId(userId);
  if (!id) {
    throw new Error("无法获取用户资讯列表。请先登录后重试。");
  }
  return requestJson(`/api/users/${id}/information${toQueryString(params)}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 获取指定用户的收藏列表
 * @param {string|number} userId 用户 ID
 * @param {object} [params] 查询参数（分页、排序等）
 * @returns {Promise<Array>}
 */
export async function getUserFavorites(userId, params = {}) {
  const id = resolveCurrentUserId(userId);
  if (!id) {
    throw new Error("无法获取用户收藏列表。请先登录后重试。");
  }
  const queryParams = { ...params, userId: id };
  const query = new URLSearchParams();

  Object.entries(queryParams).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      query.append(key, String(value));
    }
  });

  const queryString = query.toString() ? `?${query.toString()}` : "";
  return requestJson(`/api/users/${id}/favorites${queryString}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 更新用户头像
 * @param {string|number} userId 用户 ID
 * @param {number|string} imageId 图片 ID（通过 POST /api/images 上传得到）
 * @returns {Promise<any>} 返回 UpdateUserAvatarResponse，包含新的 avatarUrl
 */
export async function updateUserAvatar(userId, imageId) {
  return requestJson(`/api/users/${userId}/avatar`, {
    method: "PUT",
    auth: true,
    body: { imageId },
  });
}

/**
 * 更新"当前登录用户"头像。
 * 若未显式传入 userId，则尝试从 campushub_user 推断。
 * @param {number|string} imageId 图片 ID
 * @param {string|number} [userId] 可选用户 ID
 * @returns {Promise<any>}
 */
export async function updateCurrentUserAvatar(imageId, userId) {
  const id = resolveCurrentUserId(userId);

  if (!id) {
    throw new Error("缺少 userId，无法更新头像。请先登录后重试。");
  }

  return updateUserAvatar(id, imageId);
}

/**
 * 按昵称/学号搜索用户
 * @param {string} keyword 搜索关键词
 * @returns {Promise<any>}
 */
export async function searchUsers(keyword) {
  return requestJson(`/api/users/search?keyword=${encodeURIComponent(keyword)}`, {
    method: "GET",
    auth: true,
  });
}
