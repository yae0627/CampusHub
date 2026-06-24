<!--
  PersonalSpaceView - 个人空间页面
  功能说明：
  - 根据用户 ID 获取用户个人资料（昵称、身份、信用分、邮箱、校区）
  - 获取用户发布的需求列表（支持点击查看详情）
  - 获取用户发布的信息/咨询列表（支持点击查看详情）
  - 获取用户的收藏列表（支持点击查看详情）
  - 支持三个标签页切换：需求、咨询、收藏
  - 非本人的空间显示"联系"按钮，可跳转到私聊页面
  - 本人的空间显示编辑个人信息等功能
  - 加载状态和错误状态处理
-->

<script setup>
import { onMounted, ref, computed, watch, reactive } from "vue";
import { useRouter, useRoute } from "vue-router";
import PageLayout from "../components/PageLayout.vue";
import ContentCard from "../components/ContentCard.vue";
import OrderCard from "../components/OrderCard.vue";
import PageHeader from "../components/PageHeader.vue";
import BackToTop from "../components/BackToTop.vue";
import AvatarSelector from "../components/AvatarSelector.vue";
import { useContentMapper } from "../composables/useContentMapper";
import { useContentActions } from "../composables/useContentActions";
import { useDemandFilter } from "../composables/useDemandFilter";
import { useAuth } from "../composables/useAuth";
import { useProfile } from "../composables/useProfile";
import {
  getUserProfile,
  getUserDemands,
  getUserInformation,
  getUserFavorites,
  getMyFavorites,
} from "@/services/userApi";

const router = useRouter();
const route = useRoute();
const { mapDemandToCard, mapInformationToCard } = useContentMapper();
const { goToDetail, handleToggleFavorite, handleToggleLike, goToAuthorSpace } =
  useContentActions();
const { isLoggedIn, userProfile: currentUserProfile } = useAuth();
const {
  submitLocked,
  feedback,
  showFeedback,
  clearFeedback,
  updateProfile: updateProfileAction,
} = useProfile();

const campusOptions = ["鼓楼校区", "仙林校区", "浦口校区", "苏州校区"];
const editProfileVisible = ref(false);
const campusMenuOpen = ref(false);
const profileDraft = reactive({
  nickname: "",
  campus: "",
  email: "",
});

// ===== 页面数据状态 =====
const userId = computed(() => route.params.userId || "current");
const loading = ref(true);
const error = ref(null);
const notLoggedIn = ref(false);
const isOwnSpace = ref(false);
const activeTab = ref(route.query.tab || "demand");

// 用户个人资料
const profile = ref({
  nickname: "",
  identity: "",
  credit: 0,
  email: "",
  campus: "",
  userId: "",
});

// 用户列表数据
const demandList = ref([]);
const infoList = ref([]);
const favoriteList = ref([]);

const { statusFilter, filterTabs, sortedDemands, setStatusFilter } = useDemandFilter(demandList);

// ===== 计算属性 =====
const currentList = computed(() => {
  if (activeTab.value === "demand") return sortedDemands.value;
  if (activeTab.value === "info") return infoList.value;
  return favoriteList.value;
});

// ===== 数据获取函数 =====
function goLogin() {
  router.push("/auth");
}

async function fetchUserSpaceData() {
  loading.value = true;
  error.value = null;
  notLoggedIn.value = false;

  const currentId = userId.value;

  if ((currentId === "current" || currentId === "self") && !isLoggedIn.value) {
    notLoggedIn.value = true;
    loading.value = false;
    return;
  }

  try {
    const [profileData, demandsRes, infosRes, favoritesRes] = await Promise.all(
      [
        getUserProfile(currentId),
        getUserDemands(currentId),
        getUserInformation(currentId),
        getUserFavorites(currentId),
      ],
    );

    let favoriteIds = new Set();
    if (isLoggedIn.value) {
      try {
        const myFavs = await getMyFavorites();
        favoriteIds = new Set(
          (myFavs?.data?.items || []).map((f) =>
            (f.contentId || f.id).toString(),
          ),
        );
      } catch (fErr) {
        console.warn("同步收藏状态失败", fErr);
      }
    }

    profile.value = profileData;

    demandList.value = (demandsRes?.data?.items || [])
      .map((item) => mapDemandToCard(item, favoriteIds))
      .filter(Boolean);

    infoList.value = (infosRes?.data?.items || [])
      .map((item) => mapInformationToCard(item, favoriteIds))
      .filter(Boolean);

    favoriteList.value = (favoritesRes?.data?.items || [])
      .map((item) => {
        const ct = (item.contentType || item.type || "").toUpperCase();
        const card =
          ct === "DEMAND"
            ? mapDemandToCard(item, new Set())
            : mapInformationToCard(item, new Set());
        return card ? { ...card, favorite: true } : null;
      })
      .filter(Boolean);

    isOwnSpace.value =
      currentId === "current" ||
      currentId === "self" ||
      (isLoggedIn.value &&
        currentUserProfile.userId?.toString() ===
          profile.value.userId?.toString());
  } catch (err) {
    error.value =
      err instanceof Error ? err.message : "加载个人空间失败，请稍后重试。";
  } finally {
    loading.value = false;
  }
}

// ===== 业务逻辑函数 =====
function contactUser() {
  router.push(`/messages/${profile.value.userId}`);
}

async function toggleFavorite(card) {
  const success = await handleToggleFavorite(card);
  if (success && !card.favorite && activeTab.value === "favorite") {
    favoriteList.value = favoriteList.value.filter(
      (item) => item.id !== card.id,
    );
  }
}

async function toggleLike(card) {
  await handleToggleLike(card);
}

function openProfileEditor() {
  profileDraft.nickname = profile.value.nickname;
  profileDraft.campus = profile.value.campus || campusOptions[0];
  profileDraft.email = profile.value.email;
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

function handleAvatarUpdated(newAvatarUrl) {
  profile.value.avatarUrl = newAvatarUrl;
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
  });

  if (success) {
    profile.value.nickname = profileDraft.nickname.trim();
    profile.value.campus = profileDraft.campus;
    profile.value.email = profileDraft.email.trim();
    closeProfileEditor();
  }
}

/**
 * 重新加载数据
 */
function reload() {
  fetchUserSpaceData();
}

/**
 * 切换标签页并同步到 URL
 */
function switchTab(tab) {
  activeTab.value = tab;
  const query = { ...route.query, tab };
  router.replace({ query });
}

// ===== 生命周期钩子 =====
// 页面挂载时获取用户空间数据
onMounted(() => {
  fetchUserSpaceData();
});

// 监听 userId 的变化，当从一个个人空间跳转到另一个时重新获取数据
watch(userId, () => {
  fetchUserSpaceData();
});
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <!-- 加载状态 -->
      <section v-if="loading" class="glass-card loading-state">
        <div class="loading-spinner">加载中...</div>
      </section>

      <!-- 未登录状态 -->
      <section v-else-if="notLoggedIn" class="glass-card error-state">
        <div class="error-message">
          <h2>请先登录</h2>
          <p>访问个人空间需要登录，请登录后重试。</p>
          <button class="primary-button" @click="goLogin">前往登录</button>
        </div>
      </section>

      <!-- 错误状态 -->
      <section v-else-if="error" class="glass-card error-state">
        <div class="error-message">
          <h2>加载失败</h2>
          <p>{{ error }}</p>
          <button class="secondary-button" @click="reload">重新加载</button>
        </div>
      </section>

      <!-- 正常内容 -->
      <template v-else>
        <PageHeader
          :title="isOwnSpace ? '我的空间' : `${profile.nickname} 的空间`"
          :show-search="false"
        />

        <!-- 个人资料卡片 -->
        <section class="glass-card hero">
          <div class="cover"></div>
          <div class="profile-row">
            <div class="avatar">
              {{ (profile.nickname || "?").slice(0, 1) }}
            </div>
            <div class="profile-info">
              <h1 class="design-title">{{ profile.nickname }}</h1>
              <p class="design-desc">
                {{ profile.identity }} · 信用分： {{ profile.credit }} ·
                {{ profile.email || "暂未提供邮箱" }} · {{ profile.campus }}
              </p>
            </div>
            <button
              v-if="!isOwnSpace"
              class="primary-button"
              type="button"
              @click="contactUser"
            >
              联系
            </button>
            <button
              v-else
              class="primary-button"
              type="button"
              @click="openProfileEditor"
            >
              编辑资料
            </button>
          </div>
        </section>

        <!-- 内容列表卡片 -->
        <section class="glass-card">
          <div class="chip-row">
            <button
              :class="['chip', { 'chip--active': activeTab === 'demand' }]"
              type="button"
              @click="switchTab('demand')"
            >
              全部需求
            </button>
            <button
              :class="['chip', { 'chip--active': activeTab === 'info' }]"
              type="button"
              @click="switchTab('info')"
            >
              全部咨询
            </button>
            <button
              :class="['chip', { 'chip--active': activeTab === 'favorite' }]"
              type="button"
              @click="switchTab('favorite')"
            >
              收藏中心
            </button>
          </div>

          <div v-if="activeTab === 'demand'" class="status-filter-row">
            <button
              v-for="tab in filterTabs"
              :key="tab.key"
              :class="['status-tab', { 'status-tab--active': statusFilter === tab.key }]"
              type="button"
              @click="setStatusFilter(tab.key)"
            >
              {{ tab.label }}
            </button>
          </div>

          <div v-if="currentList.length > 0" class="card-grid">
            <template v-for="card in currentList" :key="card.id">
              <OrderCard
                v-if="card.type === 'order'"
                :item="card"
                @click="goToDetail"
                @authorClick="goToAuthorSpace"
              />
              <ContentCard
                v-else
                :item="card"
                @click="goToDetail"
                @toggleFavorite="toggleFavorite"
                @toggleLike="toggleLike"
                @authorClick="goToAuthorSpace"
              />
            </template>
          </div>

          <p v-else class="empty-tip">
            {{
              activeTab === "demand"
                ? "还没有发布需求"
                : activeTab === "info"
                  ? "还没有发布咨询"
                  : "还没有收藏内容"
            }}
          </p>
        </section>
      </template>
    </section>
  </PageLayout>
    <BackToTop />

    <Teleport to="body">
      <div
        v-if="editProfileVisible"
        class="overlay"
        @click.self="closeProfileEditor"
      >
        <section class="modal">
          <h3>编辑个人资料</h3>

          <AvatarSelector
            :nickname="profile.nickname"
            :avatar-url="profile.avatarUrl"
            :user-id="profile.userId"
            @avatar-updated="handleAvatarUpdated"
          />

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

          <div
            v-if="feedback.text"
            :class="['feedback', `feedback--${feedback.type}`]"
          >
            {{ feedback.text }}
          </div>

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
</template>

<style scoped>
.hero {
  padding-top: 12px;
}

.cover {
  height: 120px;
  border-radius: 14px;
  background: linear-gradient(
    120deg,
    var(--color-primary-soft),
    var(--surface-glow-bottom)
  );
  display: grid;
  place-items: center;
}

.profile-row {
  margin-top: 12px;
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 12px;
  align-items: center;
}

.avatar {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 1.4rem;
  flex-shrink: 0;
}

.profile-info {
  display: grid;
  gap: 4px;
}

.chip-row {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.card-grid {
  column-count: auto;
  column-width: 220px;
  column-gap: 16px;
  padding: 8px 0;
}

.empty-tip {
  text-align: center;
  color: var(--color-text);
  padding: 24px 0;
  font-size: 0.95rem;
}

.loading-state,
.error-state {
  min-height: 300px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
}

.loading-spinner {
  font-size: 1.1rem;
  color: var(--color-text);
}

.error-message {
  text-align: center;
  max-width: 400px;
}

.error-message h2 {
  margin: 0 0 12px;
  color: var(--error);
  font-size: 1.3rem;
}

.error-message p {
  margin: 0 0 20px;
  color: var(--color-text);
  line-height: 1.5;
}

@media (max-width: 768px) {
  .profile-row {
    grid-template-columns: auto 1fr;
  }

  .primary-button {
    width: 100%;
  }

  .card-grid {
    column-width: 100%;
    column-count: 1;
  }
}

.status-filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.status-tab {
  border: 1px solid var(--line-default);
  background: var(--bg-card);
  border-radius: 999px;
  padding: 5px 14px;
  font-size: 0.82rem;
  color: var(--color-heading);
  cursor: pointer;
  transition: all 0.2s;
}

.status-tab:hover {
  border-color: var(--color-primary);
}

.status-tab--active {
  color: var(--text-inverse);
  border-color: var(--color-primary-hover);
  background: var(--color-primary);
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

.modal {
  width: min(520px, 100%);
  background: var(--surface-card-elevated);
  border: 1px solid var(--color-border);
  border-radius: 22px;
  padding: 20px;
  box-shadow: var(--shadow-strong);
  backdrop-filter: blur(10px);
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.modal h3 {
  margin: 0;
}

.field-row {
  display: grid;
  gap: 6px;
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
}

.field-input:focus {
  border-color: var(--color-primary);
  box-shadow: var(--focus-ring);
}

.field-row--select {
  position: relative;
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
}

.primary-button {
  color: var(--text-inverse);
  background: linear-gradient(
    135deg,
    var(--color-primary) 0%,
    var(--color-primary-hover) 100%
  );
}

.secondary-button {
  color: var(--color-primary-hover);
  background: var(--color-primary-soft);
}

.primary-button:disabled {
  cursor: not-allowed;
  opacity: 0.68;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.feedback {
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
</style>
