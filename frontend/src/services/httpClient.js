/**
 * HTTP 客户端与本地登录态工具。
 * - Token: campushub_token
 * - User: campushub_user
 */
/**
 * 检查用户是否已登录
 * @returns {boolean} 是否已登录
 */
export function isLoggedIn() {
  return !!getAuthToken();
}

export function getAuthToken() {
  return localStorage.getItem("campushub_token");
}

export function getCurrentUserRaw() {
  return localStorage.getItem("campushub_user");
}

export function saveAuthToken(token) {
  localStorage.setItem("campushub_token", token);
}

export function clearAuthToken() {
  localStorage.removeItem("campushub_token");
}

export function saveCurrentUser(user) {
  localStorage.setItem("campushub_user", JSON.stringify(user));
}

export function getCurrentUser() {
  const raw = getCurrentUserRaw();

  if (!raw) {
    return null;
  }

  try {
    return JSON.parse(raw);
  } catch (_error) {
    return null;
  }
}

export function clearCurrentUser() {
  localStorage.removeItem("campushub_user");
}

export function clearAuthTokenAndUser() {
  localStorage.removeItem("campushub_token");
  localStorage.removeItem("campushub_user");
}

/**
 * 统一 JSON 请求方法。
 * @param {string} url 接口路径
 * @param {object} [options] 请求配置
 * @param {boolean} [options.auth=false] 是否附带 Bearer Token
 * @param {object} [options.body] JSON 请求体
 * @param {object} [options.headers] 额外请求头
 * @returns {Promise<any>} 后端统一响应体
 */
export async function requestJson(url, options = {}) {
  const {
    auth = false,
    body,
    headers: customHeaders,
    ...restOptions
  } = options;
  const headers = {
    "Content-Type": "application/json",
    ...customHeaders,
  };

  if (auth) {
    const token = getAuthToken();

    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
  }

  const response = await fetch(url, {
    ...restOptions,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const responseBody = await response.json().catch(() => null);

  if (!response.ok) {
    const error = new Error(responseBody?.message || "请求失败，请稍后重试。");
    error.code = responseBody?.code;
    error.status = response.status;
    throw error;
  }

  return responseBody;
}
