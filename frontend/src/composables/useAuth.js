import { ref, reactive } from "vue";
import { useRouter } from "vue-router";
import {
  login as loginApi,
  register as registerApi,
} from "../services/authApi";
import { getUserMe } from "../services/userApi";
import {
  getAuthToken,
  saveAuthToken,
  saveCurrentUser,
  getCurrentUserRaw,
  clearAuthTokenAndUser,
  isLoggedIn as checkIsLoggedIn,
} from "../services/httpClient";

export function useAuth() {
  const router = useRouter();
  const isLoggedIn = ref(checkIsLoggedIn());
  const userProfile = reactive({
    userId: "",
    nickname: "校园用户",
    avatarUrl: "",
    campus: "鼓楼校区",
    email: "",
    identity: "",
  });

  const loading = ref(false);
  const error = ref(null);

  // 初始化时同步状态
  syncUserState();

  /**
   * 同步本地存储的用户状态到响应式变量
   */
  function syncUserState() {
    const rawUser = getCurrentUserRaw();
    if (!rawUser) return;

    try {
      const user = JSON.parse(rawUser);
      Object.assign(userProfile, {
        userId: user.userId || "",
        nickname: user.nickname || "校园用户",
        avatarUrl: user.avatarUrl || "",
        campus: user.campus || "鼓楼校区",
        email: user.email || "",
        identity: user.identity || "",
      });
      isLoggedIn.value = true;
    } catch (err) {
      console.error("Failed to parse user data from localStorage", err);
    }
  }

  /**
   * 验证 Token 并更新用户信息
   */
  async function validateToken() {
    if (!getAuthToken()) {
      isLoggedIn.value = false;
      return;
    }

    try {
      const response = await getUserMe();
      if (response && response.data) {
        const user = response.data;
        saveCurrentUser(user);
        Object.assign(userProfile, user);
        isLoggedIn.value = true;
      } else {
        logout();
      }
    } catch (err) {
      console.error("Token validation failed", err);
      logout();
    }
  }

  /**
   * 登录
   */
  async function login(credentials) {
    loading.value = true;
    error.value = null;
    try {
      const response = await loginApi(credentials);
      // loginApi 内部应该已经通过 saveAuthToken 和 saveCurrentUser 保存了状态
      isLoggedIn.value = true;
      syncUserState();
      return response;
    } catch (err) {
      error.value = err.message || "登录失败";
      throw err;
    } finally {
      loading.value = false;
    }
  }

  /**
   * 注册
   */
  async function register(data) {
    loading.value = true;
    error.value = null;
    try {
      const response = await registerApi(data);
      return response;
    } catch (err) {
      error.value = err.message || "注册失败";
      throw err;
    } finally {
      loading.value = false;
    }
  }

  /**
   * 退出登录
   */
  function logout() {
    clearAuthTokenAndUser();
    isLoggedIn.value = false;
    Object.assign(userProfile, {
      userId: "",
      nickname: "校园用户",
      avatarUrl: "",
      campus: "鼓楼校区",
      email: "",
      identity: "",
    });
    if (router) router.push("/auth");
  }

  return {
    isLoggedIn,
    userProfile,
    loading,
    error,
    syncUserState,
    validateToken,
    login,
    register,
    logout,
  };
}
