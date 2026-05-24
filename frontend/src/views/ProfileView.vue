<!--
  ProfileView - 用户资料个人中心页面
  功能说明：
  - 显示用户基本信息（昵称、身份、校区、邮箱、头像）
  - 支持编辑资料（昵称、校区、邮箱、头像）
  - 支持修改密码
  - 支持注销账户
  - 导航到其他功能页面（我的目录、收藏、消息、信用、纠纷）
  - 个人空间导航
  - 登出功能
-->

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { isLoggedIn } from "../services/httpClient";
import { getUserMe } from "../services/userApi";
import { useProfile } from "../composables/useProfile";
import { useAuth } from "../composables/useAuth";
import ArrowButton from "@/components/ArrowButton.vue";

const router = useRouter();
const campusOptions = ["鼓楼校区", "仙林校区", "浦口校区", "苏州校区"];

const { logout } = useAuth();
const {
  userProfile,
  submitLocked,
  feedback,
  showFeedback,
  clearFeedback,
  updateProfile: updateProfileAction,
  changePassword: changePasswordAction,
  deactivateAccount: deactivateAccountAction,
} = useProfile();

// ===== 用户数据 (本地同步变量) =====
const user = reactive({
  nickname: "",
  identity: "",
  campus: "",
  email: "",
  avatarUrl: "",
});

// 编辑资料草稿
const profileDraft = reactive({
  nickname: "",
  campus: "",
  email: "",
  avatarUrl: "",
});

// 修改密码表单数据
const passwordForm = reactive({
  oldPassword: "",
  newPassword: "",
  confirmPassword: "",
});

const navigationItems = [
  { label: "我的目录", route: "/directory" },
  { label: "我的收藏", route: "/favorites" },
  { label: "消息中心", route: "/messages" },
  { label: "信用中心", route: "/credit" },
  { label: "纠纷中心", route: "/disputes" },
];

const expandedAction = ref(null);
const editProfileVisible = ref(false);
const campusMenuOpen = ref(false);
const notLoggedIn = ref(false);
const confirmDialog = reactive({
  visible: false,
  type: "",
  message: "",
});
const avatarInputRef = ref(null);

const avatarLetter = computed(() =>
  (user.nickname?.trim()?.slice(0, 1) || "U").toUpperCase(),
);

const isAdmin = computed(() => user.identity === "管理员");

function navigateTo(route) {
  router.push(route);
}

function navigateToPersonalSpace() {
  router.push("/personal-space");
}

function toggleAction(key) {
  expandedAction.value = expandedAction.value === key ? null : key;
}

function openProfileEditor() {
  profileDraft.nickname = user.nickname;
  profileDraft.campus = user.campus || campusOptions[0];
  profileDraft.email = user.email;
  profileDraft.avatarUrl = user.avatarUrl;
  campusMenuOpen.value = false;
  editProfileVisible.value = true;
}

function closeProfileEditor() {
  editProfileVisible.value = false;
  campusMenuOpen.value = false;
}

function toggleCampusMenu() {
  campusMenuOpen.value = !campusMenuOpen.value;
}

function pickCampus(campus) {
  profileDraft.campus = campus;
  campusMenuOpen.value = false;
}

function triggerAvatarPicker() {
  avatarInputRef.value?.click();
}

function handleAvatarInput(event) {
  const file = event.target.files?.[0];
  if (!file) return;

  const reader = new FileReader();
  reader.onload = () => {
    profileDraft.avatarUrl =
      typeof reader.result === "string" ? reader.result : "";
  };
  reader.readAsDataURL(file);
}

async function handleSaveProfile() {
  if (submitLocked.value) return;

  if (!profileDraft.nickname.trim() || !profileDraft.campus) {
    showFeedback("error", "请完整填写昵称和校区后再保存。");
    return;
  }

  const success = await updateProfileAction({
    nickname: profileDraft.nickname.trim(),
    campus: profileDraft.campus,
    email: profileDraft.email.trim(),
    avatarUrl: profileDraft.avatarUrl,
  });

  if (success) {
    // 同步本地 user 数据用于实时显示
    Object.assign(user, profileDraft);
    closeProfileEditor();
  }
}

async function handleChangePassword() {
  if (submitLocked.value) return;

  if (
    !passwordForm.oldPassword ||
    !passwordForm.newPassword ||
    !passwordForm.confirmPassword
  ) {
    showFeedback("error", "请填写原密码、新密码和确认新密码。");
    return;
  }

  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    showFeedback("error", "新密码与确认新密码不一致。");
    return;
  }

  const success = await changePasswordAction({
    oldPassword: passwordForm.oldPassword,
    newPassword: passwordForm.newPassword,
    confirmPassword: passwordForm.confirmPassword,
  });

  if (success) {
    passwordForm.oldPassword = "";
    passwordForm.newPassword = "";
    passwordForm.confirmPassword = "";
    expandedAction.value = null;
  }
}

function showConfirm(type) {
  confirmDialog.type = type;
  if (type === "logout") {
    confirmDialog.message = "你确定要退出登录吗？";
  } else if (type === "deactivate") {
    confirmDialog.message = "账户注销后将无法找回，确认继续吗？";
  }
  confirmDialog.visible = true;
}

async function handleConfirm() {
  confirmDialog.visible = false;
  if (confirmDialog.type === "logout") {
    handleLogout();
  } else if (confirmDialog.type === "deactivate") {
    const success = await deactivateAccountAction();
    if (success) handleLogout();
  }
}

function closeConfirmDialog() {
  confirmDialog.visible = false;
}

function handleLogout() {
  logout();
  router.push("/auth");
}

async function fetchMe() {
  if (!isLoggedIn()) {
    notLoggedIn.value = true;
    router.push("/auth");
    return;
  }

  try {
    const response = await getUserMe();
    const data = response.data;
    user.nickname = data.nickname || "校园用户";
    user.identity = data.role === "ADMIN" ? "管理员" : "学生";
    user.campus = data.campus || "未设置";
    user.email = data.email || "未设置邮箱";
    user.avatarUrl = data.avatarUrl || "";
  } catch (err) {
    console.error("加载个人资料失败:", err);
    if (err.status === 401) {
      notLoggedIn.value = true;
      router.push("/auth");
    }
  }
}

onMounted(() => {
  fetchMe();
});
</script>

<template>
  <main class="profile-page">
    <!-- 未登录提示 -->
    <section v-if="notLoggedIn" class="glass-card error-state">
      <div class="error-message">
        <h2>请先登录</h2>
        <p>访问个人资料需要登录，请登录后重试。</p>
        <button class="primary-button" @click="goLogin">前往登录</button>
      </div>
    </section>

    <!-- 已登录内容 -->
    <template v-else>
      <section class="profile-header card-shell">
        <div class="avatar-container">
          <img
            v-if="user.avatarUrl"
            :src="user.avatarUrl"
            alt="用户头像"
            class="avatar"
          />
          <div v-else class="avatar avatar--fallback">{{ avatarLetter }}</div>

          <div class="user-info">
            <h2>{{ user.nickname }}</h2>
            <p class="identity">{{ user.identity }}</p>
          </div>
        </div>

        <button
          class="personal-space"
          type="button"
          @click="navigateToPersonalSpace"
        >
          <span>个人空间</span>
          <ArrowButton class="arrow-icon" :size="16" color="currentColor" />
        </button>
      </section>

      <hr />

      <section class="navigation-section">
        <button
          v-for="item in navigationItems"
          :key="item.label"
          class="nav-item"
          type="button"
          @click="navigateTo(item.route)"
        >
          {{ item.label }}
        </button>
        <button
          v-if="isAdmin"
          class="nav-item nav-item--admin"
          type="button"
          @click="navigateTo('/admin')"
        >
          ⚙️ 管理中心
        </button>
      </section>

      <hr />

      <div
        v-if="feedback.text"
        :class="['feedback', `feedback--${feedback.type}`]"
      >
        {{ feedback.text }}
      </div>

      <section class="action-section">
        <article class="action-item">
          <button
            class="action-header"
            type="button"
            @click="toggleAction('profile')"
          >
            <span>个人资料</span>
            <ArrowButton
              class="arrow-icon"
              :direction="expandedAction === 'profile' ? 'down' : 'right'"
              :size="16"
              color="currentColor"
            />
          </button>

          <div v-if="expandedAction === 'profile'" class="action-content">
            <div class="profile-info-grid">
              <div class="profile-info-card">
                <div class="profile-info-row">
                  <span class="profile-info-label">昵称</span>
                  <span class="profile-info-value">{{
                    user.nickname || "未设置"
                  }}</span>
                </div>
              </div>

              <div class="profile-info-card">
                <div class="profile-info-row">
                  <span class="profile-info-label">校区</span>
                  <span class="profile-info-value">{{
                    user.campus || "未设置"
                  }}</span>
                </div>
              </div>

              <div class="profile-info-card">
                <div class="profile-info-row">
                  <span class="profile-info-label">邮箱</span>
                  <span class="profile-info-value">{{
                    user.email || "未设置"
                  }}</span>
                </div>
              </div>
            </div>

            <button
              class="primary-button"
              type="button"
              @click="openProfileEditor"
            >
              编辑资料
            </button>
          </div>
        </article>

        <article class="action-item">
          <button
            class="action-header"
            type="button"
            @click="toggleAction('password')"
          >
            <span>修改密码</span>
            <ArrowButton
              class="arrow-icon"
              :direction="expandedAction === 'password' ? 'down' : 'right'"
              :size="16"
              color="currentColor"
            />
          </button>

          <form
            v-if="expandedAction === 'password'"
            class="action-content"
            @submit.prevent="handleChangePassword"
          >
            <label class="field-row">
              <span class="field-label">原密码</span>
              <input
                v-model="passwordForm.oldPassword"
                class="field-input"
                type="password"
                placeholder="请输入原密码"
              />
            </label>

            <label class="field-row">
              <span class="field-label">新密码</span>
              <small class="field-hint"
                >密码不得少于8个字符，必须由大写字母，小写字母，数字，符号中的至少三种组成</small
              >
              <input
                v-model="passwordForm.newPassword"
                class="field-input"
                type="password"
                placeholder="请输入新密码"
              />
            </label>

            <label class="field-row">
              <span class="field-label">确认新密码</span>
              <input
                v-model="passwordForm.confirmPassword"
                class="field-input"
                type="password"
                placeholder="请再次输入新密码"
              />
            </label>

            <button
              class="primary-button"
              type="submit"
              :disabled="submitLocked"
            >
              保存
            </button>
          </form>
        </article>

        <article class="action-item">
          <button
            class="action-header"
            type="button"
            @click="toggleAction('account')"
          >
            <span>账号管理</span>
            <ArrowButton
              class="arrow-icon"
              :direction="expandedAction === 'account' ? 'down' : 'right'"
              :size="16"
              color="currentColor"
            />
          </button>

          <div
            v-if="expandedAction === 'account'"
            class="action-content account-actions"
          >
            <button
              class="secondary-button"
              type="button"
              @click="showConfirm('deactivate')"
            >
              注销账号
            </button>
            <button
              class="secondary-button secondary-button--warn"
              type="button"
              @click="showConfirm('logout')"
            >
              退出登录
            </button>
          </div>
        </article>
      </section>

      <Teleport to="body">
        <div
          v-if="editProfileVisible"
          class="overlay"
          @click.self="closeProfileEditor"
        >
          <section class="modal">
            <h3>编辑个人资料</h3>

            <div class="avatar-upload-row">
              <span class="field-label">头像</span>
              <button
                class="avatar-upload-trigger"
                type="button"
                @click="triggerAvatarPicker"
                :title="
                  profileDraft.avatarUrl ? '点击更换头像' : '点击选择头像'
                "
              >
                <img
                  v-if="profileDraft.avatarUrl"
                  :src="profileDraft.avatarUrl"
                  alt="头像预览"
                  class="avatar-preview"
                />
                <span v-else class="avatar-placeholder">{{
                  profileDraft.nickname.slice(0, 1) || "?"
                }}</span>
                <span class="avatar-overlay">更换</span>
              </button>
              <input
                ref="avatarInputRef"
                class="avatar-input-hidden"
                type="file"
                accept="image/*"
                @change="handleAvatarInput"
              />
            </div>

            <label class="field-row">
              <span class="field-label">昵称</span>
              <input
                v-model="profileDraft.nickname"
                class="field-input"
                type="text"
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
                <span>{{ profileDraft.campus || "请选择校区" }}</span>
                <span
                  :class="['triangle', { 'triangle--open': campusMenuOpen }]"
                  aria-hidden="true"
                ></span>
              </button>
              <ul v-show="campusMenuOpen" class="select-menu">
                <li
                  v-for="campus in campusOptions"
                  :key="campus"
                  class="select-item"
                  @click="pickCampus(campus)"
                >
                  {{ campus }}
                </li>
              </ul>
            </div>

            <label class="field-row">
              <span class="field-label">邮箱</span>
              <input
                v-model="profileDraft.email"
                class="field-input"
                type="email"
                placeholder="请输入邮箱"
              />
            </label>

            <div class="modal-actions">
              <button
                class="secondary-button"
                type="button"
                @click="closeProfileEditor"
              >
                取消
              </button>
              <button
                class="primary-button"
                type="button"
                :disabled="submitLocked"
                @click="handleSaveProfile"
              >
                保存
              </button>
            </div>
          </section>
        </div>
      </Teleport>

      <Teleport to="body">
        <div
          v-if="confirmDialog.visible"
          class="overlay"
          @click.self="closeConfirmDialog"
        >
          <section class="confirm-modal">
            <h3>操作确认</h3>
            <p>{{ confirmDialog.message }}</p>

            <div class="modal-actions">
              <button
                class="secondary-button"
                type="button"
                @click="closeConfirmDialog"
              >
                取消
              </button>
              <button
                class="primary-button"
                type="button"
                @click="handleConfirm"
              >
                确认
              </button>
            </div>
          </section>
        </div>
      </Teleport>
    </template>
  </main>
</template>

<style scoped>
.profile-page {
  min-height: 100vh;
  max-width: 980px;
  margin: 0 auto;
  padding: 28px 18px 40px;
  background-attachment: fixed;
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

.card-shell {
  position: relative;
  overflow: hidden;
  background: var(--surface-card-translucent);
  border: 1px solid var(--color-border);
  border-radius: 28px;
  box-shadow: var(--shadow-strong);
  backdrop-filter: blur(16px);
  padding: 18px;
}

.card-shell::before {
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

.profile-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.avatar-container {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 62px;
  height: 62px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #e8ebf5;
}

.avatar--fallback {
  display: grid;
  place-items: center;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-weight: 700;
}

.user-info h2 {
  margin: 0;
  font-size: 1.65rem;
  color: var(--color-heading);
}

.identity {
  margin: 4px 0 0;
  color: var(--color-text);
  font-size: 0.96rem;
}

.personal-space {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: transparent;
  color: var(--color-primary-hover);
  font-size: 0.98rem;
  font-weight: 700;
  cursor: pointer;
}

.arrow-icon {
  transition: transform 0.2s ease;
}

hr {
  border: none;
  border-top: 1px solid var(--line-default);
  margin: 18px 0;
}

.navigation-section {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.nav-item {
  border: 1px solid var(--line-default);
  background: var(--bg-card);
  border-radius: 999px;
  padding: 10px 16px;
  min-height: 44px;
  font-size: 0.95rem;
  color: var(--color-heading);
  font-weight: 600;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    background-color 0.2s ease;
  text-align: center;
}

.nav-item:hover {
  background: var(--color-primary-soft);
  box-shadow: 0 10px 20px rgba(42, 60, 92, 0.1);
  transform: translateY(-1px);
}

.nav-item--admin {
  border-color: var(--color-primary-hover);
  background: linear-gradient(
    135deg,
    var(--color-primary-soft),
    rgba(42, 60, 92, 0.05)
  );
  color: var(--color-primary-hover);
  font-weight: 700;
}

.nav-item--admin:hover {
  background: linear-gradient(
    135deg,
    var(--color-primary-hover),
    var(--color-primary-soft)
  );
  color: white;
  box-shadow: 0 10px 25px rgba(42, 60, 92, 0.25);
}

.feedback {
  margin: 0 0 14px;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 14px;
}

.feedback--success {
  background: var(--success-soft);
  border: 1px solid var(--success-border);
  color: var(--success-text);
}

.feedback--error {
  background: var(--error-soft);
  border: 1px solid var(--error-border);
  color: var(--error-text);
}

.action-section {
  display: grid;
  gap: 12px;
}

.action-item {
  border: 1px solid var(--color-border);
  border-radius: 20px;
  background: var(--surface-card-translucent);
  box-shadow: 0 12px 30px rgba(37, 57, 95, 0.08);
  backdrop-filter: blur(12px);
}

.action-header {
  width: 100%;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border: none;
  background: transparent;
  padding: 16px 18px;
  font-size: 1rem;
  color: var(--color-heading);
  font-weight: 700;
  cursor: pointer;
}

.action-content {
  border-top: 1px solid var(--line-default);
  padding: 16px 18px;
  color: var(--color-heading);
}

.field-row {
  display: grid;
  gap: 6px;
  margin-bottom: 12px;
}

.field-label {
  font-size: 0.98rem;
  font-weight: 600;
  color: var(--color-heading);
}

.field-input {
  width: 100%;
  box-sizing: border-box;
  min-height: 48px;
  border: 1px solid var(--line-strong);
  border-radius: 14px;
  padding: 0 16px;
  font-size: 0.98rem;
  color: var(--color-heading);
  background: var(--bg-card);
  outline: none;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.field-input::placeholder {
  color: var(--color-text);
}

.field-input:focus,
.select-trigger:focus-visible {
  border-color: var(--color-primary);
  box-shadow: var(--focus-ring);
}

.field-row--select {
  position: relative;
}

.field-hint {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--color-text);
}

.select-trigger {
  width: 100%;
  min-height: 48px;
  border: 1px solid var(--line-strong);
  border-radius: 14px;
  background: var(--bg-card);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  font-size: 0.98rem;
  color: var(--color-heading);
  cursor: pointer;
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

.select-menu {
  position: absolute;
  top: 82px;
  left: 0;
  right: 0;
  margin: 0;
  padding: 0;
  list-style: none;
  border: 1px solid var(--line-default);
  border-radius: 14px;
  background: var(--bg-card);
  box-shadow: var(--shadow-panel);
  z-index: 8;
  overflow: hidden;
}

.select-item {
  padding: 12px 16px;
  border-bottom: 1px solid var(--line-default);
  cursor: pointer;
}

.select-item:last-child {
  border-bottom: 0;
}

.select-item:hover {
  background: var(--color-primary-soft);
}

.primary-button,
.secondary-button {
  min-height: 48px;
  border-radius: 999px;
  padding: 0 20px;
  border: 0;
  font-size: 0.98rem;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    opacity 0.2s ease;
}

.primary-button:disabled,
.secondary-button:disabled {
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

.secondary-button--warn {
  color: #8e2330;
  background: var(--error-soft);
}

.account-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.overlay {
  position: fixed;
  inset: 0;
  background: var(--overlay-mask);
  display: grid;
  place-items: center;
  z-index: 120;
  padding: 14px;
}

.modal,
.confirm-modal {
  width: min(520px, 100%);
  background: var(--surface-card-elevated);
  border: 1px solid var(--color-border);
  border-radius: 22px;
  padding: 20px;
  box-shadow: var(--shadow-strong);
  backdrop-filter: blur(10px);
  box-sizing: border-box;
}

.modal h3,
.confirm-modal h3 {
  margin: 0 0 12px;
}

.confirm-modal p {
  margin: 0;
  color: var(--color-text);
}

.modal-actions {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.profile-info-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
  margin-bottom: 14px;
}

.profile-info-card {
  background: var(--color-background-soft);
  border: 1px solid var(--line-default);
  border-radius: 14px;
  padding: 12px 14px;
  min-height: 64px;
  display: flex;
  align-items: center;
}

.profile-info-row {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 24px;
}

.profile-info-label {
  color: var(--color-text);
  font-weight: 600;
  white-space: nowrap;
}

.profile-info-value {
  color: var(--color-heading);
  font-weight: 700;
  text-align: left;
  word-break: break-all;
}

.profile-edit-btn {
  margin-top: 4px;
}

.avatar-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.avatar-upload-trigger {
  position: relative;
  width: 72px;
  height: 72px;
  border-radius: 50%;
  overflow: hidden;
  border: 2px solid var(--line-default);
  background: var(--color-primary-soft);
  cursor: pointer;
  padding: 0;
  transition: border-color 0.2s ease;
}

.avatar-upload-trigger:hover {
  border-color: var(--color-primary);
}

.avatar-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.5rem;
  font-weight: 700;
  color: var(--color-primary-hover);
}

.avatar-overlay {
  position: absolute;
  inset: auto 0 0 0;
  padding: 4px 0;
  font-size: 0.7rem;
  color: var(--text-inverse);
  background: rgba(0, 0, 0, 0.55);
  text-align: center;
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.avatar-upload-trigger:hover .avatar-overlay {
  opacity: 1;
}

.avatar-input-hidden {
  display: none;
}

@media (max-width: 680px) {
  .profile-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .modal-actions {
    justify-content: stretch;
  }

  .modal-actions button {
    flex: 1;
  }

  .profile-info-grid {
    grid-template-columns: 1fr;
  }
}

/* 未登录状态错误提示 */
.error-state {
  display: grid;
  place-items: center;
  min-height: 300px;
  margin: 0 auto;
  max-width: 500px;
}

.error-message {
  text-align: center;
}

.error-message h2 {
  margin: 0 0 12px;
  color: var(--color-heading);
  font-size: 1.3rem;
}

.error-message p {
  margin: 0 0 20px;
  color: var(--color-text);
  line-height: 1.5;
}
</style>
