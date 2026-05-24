import { getCurrentUser, requestJson } from "./httpClient";
import { getDemandsList, getInformationList } from "./contentApi";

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
  if (fallbackUserId) {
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
 * @param {{oldPassword:string,newPassword:string,confirmPassword?:string}} payload 密码参数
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
 * @param {{oldPassword:string,newPassword:string,confirmPassword?:string}} payload 密码参数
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
  const response = await getUserById(userId);
  const user = response.data;
  return {
    userId: user.userId || user.id,
    nickname: user.nickname,
    identity: user.identity || "普通用户",
    credit: user.credit || 0,
    email: user.email || "",
    campus: user.campus || "",
  };
}

/**
 * 获取指定用户发布的需求列表
 * 通过 ContentController 的需求接口，按 userId 进行过滤
 * @param {string|number} userId 用户 ID
 * @param {object} [params] 查询参数（分页、排序等）
 * @returns {Promise<Array>}
 */
export async function getUserDemands(userId, params = {}) {
  return getDemandsList({ ...params, userId });
}

/**
 * 获取指定用户发布的信息/咨询列表
 * 通过 ContentController 的信息接口，按 userId 进行过滤
 * @param {string|number} userId 用户 ID
 * @param {object} [params] 查询参数（分页、排序等）
 * @returns {Promise<Array>}
 */
export async function getUserInformation(userId, params = {}) {
  return getInformationList({ ...params, userId });
}

/**
 * 获取指定用户的收藏列表
 * @param {string|number} userId 用户 ID
 * @param {object} [params] 查询参数（分页、排序等）
 * @returns {Promise<Array>}
 */
export async function getUserFavorites(userId, params = {}) {
  const queryParams = { ...params, userId };
  const query = new URLSearchParams();

  Object.entries(queryParams).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      query.append(key, String(value));
    }
  });

  const queryString = query.toString() ? `?${query.toString()}` : "";
  return requestJson(`/api/users/${userId}/favorites${queryString}`, {
    method: "GET",
    auth: true,
  });
}
