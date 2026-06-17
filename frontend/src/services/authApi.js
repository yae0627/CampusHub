import {
  clearAuthToken,
  clearCurrentUser,
  requestJson,
  saveAuthToken,
  saveCurrentUser,
} from "./httpClient";

/**
 * 认证接口（AuthController）
 * - POST /api/auth/register
 * - POST /api/auth/login
 * - POST /api/auth/logout
 */

/**
 * 用户登录。
 * @param {{studentId:string,password:string}} payload 登录参数
 * @returns {Promise<any>} 登录响应（通常包含 token 与 user）
 */
export async function login(payload) {
  const result = await requestJson("/api/auth/login", {
    method: "POST",
    body: payload,
  });
  const data = result?.data || {};
  const token = data.token || result?.token;

  if (token) {
    saveAuthToken(token);
    // 保存时保留英文校区值（不转换），显示时再转换
    saveCurrentUser({
      userId: data.userId,
      studentId: data.studentId,
      nickname: data.nickname,
      campus: data.campus,
    });
  }

  return result;
}

/**
 * 用户注册。
 * @param {{studentId:string,password:string,confirmPassword:string,nickname:string,campus:string}} payload 注册参数
 * @returns {Promise<any>} 注册响应
 */
export async function register(payload) {
  return requestJson("/api/auth/register", {
    method: "POST",
    body: payload,
  });
}

/**
 * 退出登录。
 * 无论后端请求成功与否，都会清理本地 token 与用户信息。
 * @returns {Promise<void>}
 */
export async function logout() {
  try {
    await requestJson("/api/auth/logout", {
      method: "POST",
      auth: true,
    });
  } finally {
    clearAuthToken();
    clearCurrentUser();
  }
}
