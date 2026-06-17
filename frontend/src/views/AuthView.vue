<!--
  AuthView - 用户登录注册页面
  功能说明：
  - 支持登录和注册两种模式切换
  - 登录：输入学号和密码
  - 注册：需要填写学号、密码、确认密码、昵称、校区
  - 表单验证和错误提示
  - 提交过程中禁止重复提交（submitLocked）
  - 反馈消息支持成功、错误、信息提示
-->

<script setup>
import { computed, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import PageLayout from "../components/PageLayout.vue";
import { useAuth } from "../composables/useAuth";

const router = useRouter();
const { login: performLogin, register: performRegister } = useAuth();

// 校区选项列表
const campusOptions = ["鼓楼校区", "仙林校区", "浦口校区", "苏州校区"];

// ===== 页面状态 =====
// 当前认证模式：'login' | 'register'
const authMode = ref("login");
// 登录表单数据
const loginForm = reactive({
  studentId: "",
  password: "",
});

// 注册表单数据
const registerForm = reactive({
  studentId: "",
  password: "",
  confirmPassword: "",
  nickname: "",
  campus: "",
});

// UI 状态
const campusMenuOpen = ref(false); // 校区下拉菜单是否展开
const registerConfirmVisible = ref(false); // 注册确认弹窗是否展示
const feedback = ref({ type: "", text: "" }); // 反馈消息（type: 'success' | 'error' | 'info'）
const submitLocked = ref(false); // 是否锁定提交（防止重复提交）

// ===== 计算属性 =====
// 根据当前模式返回页面标题
const authTitle = computed(() =>
  authMode.value === "login" ? "用户登录" : "用户注册",
);
// 根据当前模式返回页面副标题
const authSubtitle = computed(() =>
  authMode.value === "login"
    ? "使用学号和密码登录校园平台"
    : "注册后即可使用校园平台的完整功能",
);

// ===== 反馈消息函数 =====
// 显示反馈消息
function showFeedback(type, text) {
  feedback.value = { type, text };
}

// 清除反馈消息
function clearFeedback() {
  feedback.value = { type: "", text: "" };
}

function resetRegisterModal() {
  registerConfirmVisible.value = false;
}

function switchToRegister() {
  authMode.value = "register";
  clearFeedback();
  campusMenuOpen.value = false;
}

function switchToLogin() {
  authMode.value = "login";
  registerConfirmVisible.value = false;
  campusMenuOpen.value = false;
  clearFeedback();
}

function toggleCampusMenu() {
  campusMenuOpen.value = !campusMenuOpen.value;
}

function pickCampus(campus) {
  registerForm.campus = campus;
  campusMenuOpen.value = false;
}

// ===== 表单验证函数 =====
// 验证登录表单
function validateLoginForm() {
  if (!loginForm.studentId.trim() || !loginForm.password.trim()) {
    showFeedback("error", "请输入学号和密码后再登录。");
    return false;
  }
  return true;
}

// 验证注册表单
function validateRegisterForm() {
  if (
    !registerForm.studentId.trim() ||
    !registerForm.password.trim() ||
    !registerForm.confirmPassword.trim() ||
    !registerForm.nickname.trim() ||
    !registerForm.campus.trim()
  ) {
    showFeedback("error", "请完整填写注册信息。");
    return false;
  }

  if (registerForm.password !== registerForm.confirmPassword) {
    showFeedback("error", "两次输入的密码不一致。\n");
    return false;
  }

  return true;
}

// ===== 表单提交函数 =====
// 处理登录提交
async function handleLogin() {
  if (!validateLoginForm() || submitLocked.value) {
    return;
  }

  submitLocked.value = true;
  clearFeedback();

  try {
    await performLogin({
      studentId: loginForm.studentId.trim(),
      password: loginForm.password,
    });

    showFeedback("success", "登录成功，已完成认证，正在进入主页。");
    await router.push("/home");
  } catch (error) {
    const msg =
      error instanceof Error
        ? error.message
        : "登录失败，请检查后端服务是否已启动。";
    const code = error.code ? ` [${error.code}]` : "";
    showFeedback("error", `${msg}${code}`);
  } finally {
    submitLocked.value = false;
  }
}

async function handleRegisterRequest() {
  if (!validateRegisterForm() || submitLocked.value) {
    return;
  }

  registerConfirmVisible.value = true;
  clearFeedback();
}

async function handleRegisterConfirm() {
  if (submitLocked.value) {
    return;
  }

  submitLocked.value = true;
  clearFeedback();

  try {
    await performRegister({
      studentId: registerForm.studentId.trim(),
      password: registerForm.password,
      confirmPassword: registerForm.confirmPassword,
      nickname: registerForm.nickname.trim(),
      campus: registerForm.campus,
    });

    showFeedback("success", "注册成功，已返回登录界面。");
    loginForm.studentId = registerForm.studentId.trim();
    loginForm.password = "";
    registerForm.password = "";
    registerForm.confirmPassword = "";
    registerForm.nickname = "";
    registerForm.campus = "";
    switchToLogin();
  } catch (error) {
    showFeedback(
      "error",
      error instanceof Error ? error.message : "注册失败，请稍后重试。",
    );
  } finally {
    submitLocked.value = false;
    resetRegisterModal();
  }
}

function handleRegisterCancel() {
  resetRegisterModal();
}
</script>

<template>
  <PageLayout to="/home">
    <div class="auth-page">
    <section class="auth-shell">
      <div class="auth-card">
        <div class="auth-card__header">
          <p class="eyebrow">CampusHub</p>
          <h1>{{ authTitle }}</h1>
          <p class="subtitle">{{ authSubtitle }}</p>
        </div>

        <div
          v-if="feedback.text"
          :class="['feedback', `feedback--${feedback.type}`]"
        >
          {{ feedback.text }}
        </div>

        <form
          v-if="authMode === 'login'"
          class="auth-form"
          @submit.prevent="handleLogin"
        >
          <label class="field-row">
            <span class="field-label">学号</span>
            <input
              v-model="loginForm.studentId"
              class="field-input"
              type="text"
              autocomplete="username"
              placeholder="请输入学号"
            />
          </label>

          <label class="field-row">
            <span class="field-label">密码</span>
            <input
              v-model="loginForm.password"
              class="field-input"
              type="password"
              autocomplete="current-password"
              placeholder="请输入密码"
            />
          </label>

          <button class="primary-button" type="submit" :disabled="submitLocked">
            登录
          </button>

          <div class="divider"><span></span></div>

          <p class="switch-tip">还没有账户？</p>
          <button
            class="secondary-button"
            type="button"
            @click="switchToRegister"
          >
            立即注册
          </button>
        </form>

        <form v-else class="auth-form" @submit.prevent="handleRegisterRequest">
          <label class="field-row">
            <span class="field-label">学号</span>
            <input
              v-model="registerForm.studentId"
              class="field-input"
              type="text"
              autocomplete="username"
              placeholder="请输入学号"
            />
          </label>

          <label class="field-row">
            <span class="field-label">密码</span>
            <input
              v-model="registerForm.password"
              class="field-input"
              type="password"
              autocomplete="new-password"
              placeholder="请输入密码"
            />
            <small class="field-hint">
              密码不得少于8个字符，必须由大写字母，小写字母，数字，符号中的至少三种组成
            </small>
          </label>

          <label class="field-row">
            <span class="field-label">确认密码</span>
            <input
              v-model="registerForm.confirmPassword"
              class="field-input"
              type="password"
              autocomplete="new-password"
              placeholder="请再次输入密码"
            />
          </label>

          <label class="field-row">
            <span class="field-label">昵称</span>
            <input
              v-model="registerForm.nickname"
              class="field-input"
              type="text"
              autocomplete="nickname"
              placeholder="请输入昵称"
            />
          </label>

          <div class="field-row field-row--select">
            <span class="field-label">校区</span>
            <button
              class="select-trigger"
              type="button"
              @click="toggleCampusMenu"
            >
              <span>{{ registerForm.campus || "请选择校区" }}</span>
              <span
                :class="['triangle', { 'triangle--open': campusMenuOpen }]"
                aria-hidden="true"
              ></span>
            </button>
          </div>

          <transition name="dropdown">
            <div v-if="campusMenuOpen" class="campus-menu">
              <button
                v-for="campus in campusOptions"
                :key="campus"
                class="campus-option"
                type="button"
                @click="pickCampus(campus)"
              >
                {{ campus }}
              </button>
            </div>
          </transition>

          <button class="primary-button" type="submit" :disabled="submitLocked">
            注册
          </button>
        </form>
      </div>
    </section>

    <div v-if="registerConfirmVisible" class="modal-mask" role="presentation">
      <div
        class="modal-card"
        role="dialog"
        aria-modal="true"
        aria-labelledby="register-confirm-title"
      >
        <h2 id="register-confirm-title">注册提示</h2>
        <p>当前平台不提供密码找回功能，请确保记住你的密码</p>
        <div class="modal-actions">
          <button
            class="primary-button"
            type="button"
            :disabled="submitLocked"
            @click="handleRegisterConfirm"
          >
            确认
          </button>
          <button
            class="ghost-button"
            type="button"
            :disabled="submitLocked"
            @click="handleRegisterCancel"
          >
            取消
          </button>
        </div>
      </div>
    </div>
    </div>
  </PageLayout>
</template>

<style scoped>
.auth-page {
  min-height: 100%;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(
      circle at top left,
      var(--surface-glow-top),
      transparent 36%
    ),
    radial-gradient(
      circle at bottom right,
      var(--surface-glow-bottom),
      transparent 32%
    ),
    linear-gradient(
      160deg,
      var(--surface-gradient-start) 0%,
      var(--surface-gradient-mid) 52%,
      var(--surface-gradient-end) 100%
    );
}

.auth-shell {
  width: min(100%, 560px);
}

.auth-card {
  position: relative;
  overflow: hidden;
  padding: 36px 32px 30px;
  border: 1px solid var(--color-border);
  border-radius: 28px;
  background: var(--surface-card-translucent);
  box-shadow: var(--shadow-strong);
  backdrop-filter: blur(16px);
}

.auth-card::before {
  content: "";
  position: absolute;
  inset: 0 auto auto 0;
  width: 100%;
  height: 8px;
  background: linear-gradient(
    90deg,
    var(--color-primary) 0%,
    var(--color-primary-hover) 46%,
    var(--brand-accent) 100%
  );
}

.auth-card__header {
  margin-bottom: 22px;
  text-align: center;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 0.78rem;
  font-weight: 700;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: var(--color-text);
}

h1 {
  margin: 0;
  font-size: 2rem;
  line-height: 1.2;
  font-weight: 700;
  color: var(--color-heading);
}

.subtitle {
  margin-top: 10px;
  color: var(--color-text);
  font-size: 0.96rem;
}

.feedback {
  margin-bottom: 18px;
  padding: 12px 14px;
  border-radius: 14px;
  font-size: 0.95rem;
}

.feedback--success {
  color: var(--success-text);
  background: var(--success-soft);
  border: 1px solid var(--success-border);
}

.feedback--error {
  color: var(--error-text);
  background: var(--error-soft);
  border: 1px solid var(--error-border);
}

.auth-form {
  display: grid;
  gap: 14px;
}

.field-row {
  display: grid;
  grid-template-columns: 72px 1fr;
  align-items: center;
  gap: 12px;
}

.field-row--select {
  align-items: start;
}

.field-label {
  font-size: 0.98rem;
  font-weight: 600;
  color: var(--color-heading);
}

.field-input,
.select-trigger {
  width: 100%;
  min-height: 48px;
  padding: 0 16px;
  border: 1px solid var(--line-strong);
  border-radius: 14px;
  font-size: 0.98rem;
  color: var(--color-heading);
  background: var(--bg-card);
  outline: none;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.2s ease;
}

.field-input::placeholder,
.select-trigger span:first-child {
  color: var(--color-text);
}

.field-input:focus,
.select-trigger:focus-visible {
  border-color: var(--color-primary);
  box-shadow: var(--focus-ring);
}

.field-hint {
  grid-column: 2 / -1;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--color-text);
}

.select-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
  text-align: left;
}

.triangle {
  width: 0;
  height: 0;
  border-style: solid;
  border-width: 6px 0 6px 8px;
  border-color: transparent transparent transparent var(--color-text);
  transition: transform 0.2s ease;
  transform-origin: center;
}

.triangle--open {
  transform: rotate(90deg);
}

.campus-menu {
  margin: -4px 0 4px 84px;
  overflow: hidden;
  border: 1px solid var(--line-default);
  border-radius: 14px;
  background: var(--bg-card);
  box-shadow: var(--shadow-panel);
}

.campus-option {
  display: block;
  width: 100%;
  padding: 12px 16px;
  border: 0;
  border-bottom: 1px solid var(--line-default);
  background: transparent;
  color: var(--color-heading);
  text-align: left;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.campus-option:last-child {
  border-bottom: 0;
}

.campus-option:hover {
  background: var(--color-primary-soft);
}

.primary-button,
.secondary-button,
.ghost-button {
  min-height: 48px;
  border: 0;
  border-radius: 999px;
  font-size: 0.98rem;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    opacity 0.2s ease;
}

.primary-button:disabled,
.secondary-button:disabled,
.ghost-button:disabled {
  cursor: not-allowed;
  opacity: 0.68;
}

.primary-button {
  color: var(--text-inverse);
  background: linear-gradient(
    135deg,
    var(--color-primary) 0%,
    var(--color-primary-hover) 100%
  );
  box-shadow: var(--shadow-primary);
}

.secondary-button {
  color: var(--color-primary-hover);
  background: var(--color-primary-soft);
}

.ghost-button {
  color: var(--color-text);
  background: var(--color-background-soft);
}

.primary-button:hover:not(:disabled),
.secondary-button:hover:not(:disabled),
.ghost-button:hover:not(:disabled) {
  transform: translateY(-1px);
}

.divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 2px 0 0;
}

.divider span {
  flex: 1;
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent,
    var(--line-default) 20%,
    var(--line-default) 80%,
    transparent
  );
}

.switch-tip {
  margin-top: 4px;
  text-align: center;
  color: var(--color-text);
}

.modal-mask {
  position: fixed;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 24px;
  background: var(--overlay-mask);
  backdrop-filter: blur(4px);
}

.modal-card {
  width: min(100%, 420px);
  padding: 28px;
  border-radius: 24px;
  background: var(--bg-card);
  box-shadow: 0 22px 50px rgba(16, 24, 40, 0.28);
}

.modal-card h2 {
  margin: 0 0 12px;
  font-size: 1.2rem;
  color: var(--color-heading);
}

.modal-card p {
  margin: 0;
  color: var(--color-text);
  line-height: 1.7;
}

.modal-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 22px;
}

.dropdown-enter-active,
.dropdown-leave-active {
  transition: all 0.18s ease;
}

.dropdown-enter-from,
.dropdown-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

@media (max-width: 640px) {
  .auth-card {
    padding: 28px 20px 24px;
    border-radius: 24px;
  }

  h1 {
    font-size: 1.7rem;
  }

  .field-row {
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .campus-menu {
    margin-left: 0;
  }

  .modal-actions {
    grid-template-columns: 1fr;
  }
}
</style>
