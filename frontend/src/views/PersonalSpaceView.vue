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
import { onMounted, ref, computed, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import BackFloating from "../components/BackFloating.vue";
import ContentCard from "../components/ContentCard.vue";
import OrderCard from "../components/OrderCard.vue";
import PageHeader from "../components/PageHeader.vue";
import { useContentMapper } from "../composables/useContentMapper";
import { useContentActions } from "../composables/useContentActions";
import { useAuth } from "../composables/useAuth";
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

// ===== 计算属性 =====
const currentList = computed(() => {
  if (activeTab.value === "demand") return demandList.value;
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
        const id = (item.contentId || item.id).toString();
        // 简单判断类型：如果 id 以 d- 开头或 type 是 demand
        const isDemand = id.startsWith("d-") || item.type === "demand";
        const card = isDemand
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

function editProfile() {
  router.push("/profile/edit");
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
  <main class="design-page">
    <BackFloating to="/home" />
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
              @click="editProfile"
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
  </main>
</template>

<style scoped>
/* 页面特定样式 */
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

/* 卡片网格布局 */
.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 16px;
  padding: 8px 0;
}

.info-card {
  background: var(--bg-card);
  border: 1px solid var(--line-default);
  border-radius: 16px;
  overflow: hidden;
  transition: all 0.2s ease;
  position: relative;
  display: flex;
  flex-direction: column;
}

.info-card:hover {
  box-shadow: var(--shadow-hover);
  transform: translateY(-4px);
}

.favorite-toggle {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 2;
  width: 30px;
  height: 30px;
  padding: 0;
  border: 0;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(4px);
  border-radius: 50%;
  cursor: pointer;
  display: grid;
  place-items: center;
  transition: all 0.2s ease;
  color: #94a3b8;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.favorite-toggle:hover {
  transform: scale(1.1);
  background: white;
  color: var(--warning);
}

.star-icon--filled {
  fill: var(--warning);
  stroke: var(--warning);
}

.card-cover {
  width: 100%;
  aspect-ratio: 1 / 1;
  background: var(--bg-soft);
  display: grid;
  place-items: center;
  cursor: pointer;
  overflow: hidden;
}

.cover-empty {
  font-size: 0.8rem;
  color: var(--color-primary-hover);
  opacity: 0.6;
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: var(--bg-soft);
}

.author-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px 4px;
}

.author-avatar {
  width: 20px;
  height: 20px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 0.7rem;
  font-weight: 700;
}

.author-name {
  font-size: 0.75rem;
  color: var(--color-text);
  font-weight: 600;
}

.detail {
  padding: 4px 12px 12px;
  flex: 1;
  display: flex;
  flex-direction: column;
  cursor: pointer;
}

.title {
  margin: 0 0 8px;
  font-size: 0.95rem;
  color: var(--color-heading);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.demand-meta,
.info-meta {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.8rem;
}

.reward {
  margin: 0;
  color: var(--color-primary-hover);
  font-weight: 700;
}

.meta-right {
  color: var(--color-text);
  font-size: 0.75rem;
}

.like-toggle {
  background: transparent;
  border: 0;
  padding: 0;
  color: var(--color-text);
  font-size: 0.8rem;
  cursor: pointer;
}

.like-toggle--active {
  color: var(--color-primary);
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
}
</style>
