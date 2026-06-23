<!--
  HomeView - 校园互助与资讯聚合主页
  功能说明：
  - 展示校园互助（需求）和校园资讯两个内容源
  - 支持按校区筛选、按标签筛选、搜索
  - 支持 Tab 切换（互助/咨询）和卡片点击进入详情
  - 支持用户登录态检测和个人资料显示
  - 当后端接口不可用时显示空态提示
-->

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import ContentCard from "../components/ContentCard.vue";
import PageHeader from "../components/PageHeader.vue";
import SearchInput from "../components/SearchInput.vue";
import BackToTop from "../components/BackToTop.vue";
import { useContentMapper } from "../composables/useContentMapper";
import { useContentActions } from "../composables/useContentActions";
import { useDemandFilter } from "../composables/useDemandFilter";
import { useAuth } from "../composables/useAuth";
import {
  BalanceTwo,
  Message,
  DocumentFolder,
  Star,
} from "@icon-park/vue-next";
import { getDemandsList, getInformationList } from "../services/contentApi";
import { getMyFavorites } from "../services/userApi";
import { getUnreadMessageCount } from "../services/messageApi";
import { getPendingReviewReminders } from "../services/orderApi";
import { onWebSocketMessage } from "../services/websocket";

const router = useRouter();
const route = useRoute();
const { mapDemandToCard, mapInformationToCard } = useContentMapper();
const { handleToggleFavorite, handleToggleLike, goToDetail, goToAuthorSpace } =
  useContentActions();
const { isLoggedIn, userProfile, syncUserState, validateToken } = useAuth();

// 校区选项列表
const campusOptions = ["鼓楼校区", "仙林校区", "浦口校区", "苏州校区"];

// 内容滚动区域 ref
const contentBoard = ref(null);

// ===== 页面状态管理 =====
// 校区下拉菜单相关
const campusMenuOpen = ref(false);
const selectedCampus = ref("鼓楼校区");
// 登录提示对话框
const loginPromptDialog = reactive({
  visible: false,
  message: "此操作需要先登录，请登录后重试。",
});
// 搜索和筛选
const searchKeyword = ref(route.query.search || "");
const filterOpen = ref(false);
// Tab 选择和标签筛选
const savedTab = route.query.tab;
const activeTab = ref(savedTab === "info" ? "info" : "help"); // 'help' | 'info'
const savedTags = route.query.tags;
const activeTags = ref(savedTags ? savedTags.split(",") : []);

// 导航项配置（纠纷、消息、目录、收藏）
const navItems = [
  { key: "dispute", icon: BalanceTwo, label: "纠纷", route: "/disputes?from=home" },
  { key: "message", icon: Message, label: "消息", route: "/messages?from=home" },
  { key: "directory", icon: DocumentFolder, label: "目录", route: "/directory?from=home" },
  { key: "favorite", icon: Star, label: "收藏", route: "/favorites?from=home" },
];

// 筛选标签配置
const informationTags = ["学习资料", "校园资讯", "活动通知"];
const demandTags = ["帮忙跑腿", "失物招领", "二手交易"];

// 根据当前 Tab 返回对应的筛选标签
const filterTags = computed(() =>
  activeTab.value === "help" ? demandTags : informationTags,
);

// ===== 未读消息 =====
const hasUnreadMessages = ref(false);

async function fetchUnreadCount() {
  if (!isLoggedIn.value) return;
  try {
    const res = await getUnreadMessageCount();
    hasUnreadMessages.value = (res?.data?.unreadCount || 0) > 0;
  } catch {
    hasUnreadMessages.value = false;
  }
}

async function checkReviewReminders() {
  if (!isLoggedIn.value) return;
  try {
    await getPendingReviewReminders();
  } catch {
    // 静默处理，提醒通过 WebSocket 推送
  }
}

// ===== 卡片数据 =====
// 互助需求卡片列表
const helpCards = ref([]);
// 资讯卡片列表
const infoCards = ref([]);

const { statusFilter, filterTabs, sortedDemands, setStatusFilter } = useDemandFilter(helpCards, { defaultFilter: "OPEN" });

// ===== 数据获取函数 =====
// 并发获取需求和资讯列表，以及用户的收藏列表（如果已登录），并进行同步
async function fetchData() {
  try {
    const promises = [
      getDemandsList({ sortBy: "createdDate", pageSize: 20 }),
      getInformationList({ sortBy: "createdDate", pageSize: 20 }),
    ];

    if (isLoggedIn.value) {
      promises.push(getMyFavorites());
    }

    const [demandRes, infoRes, favoriteRes] = await Promise.all(promises);
    const favoriteIds = new Set(
      (favoriteRes?.data?.items || []).map((f) =>
        (f.contentId || f.id).toString(),
      ),
    );

    helpCards.value = (demandRes?.data?.items || [])
      .map((item) => mapDemandToCard(item, favoriteIds))
      .filter(Boolean);

    infoCards.value = (infoRes?.data?.items || [])
      .map((item) => mapInformationToCard(item, favoriteIds))
      .filter(Boolean);
  } catch (_error) {
    helpCards.value = [];
    infoCards.value = [];
  }
}

// ===== 计算属性 =====
// 根据当前 Tab 返回对应的卡片列表
const currentCards = computed(() =>
  activeTab.value === "help" ? helpCards.value : infoCards.value,
);

// 根据搜索关键词、标签、校区进行多条件过滤
const filteredCards = computed(() => {
  const source = activeTab.value === "help" ? sortedDemands.value : infoCards.value;
  const keyword = searchKeyword.value.trim().toLowerCase();

  return source.filter((card) => {
    const keywordMatched =
      !keyword ||
      card.title.toLowerCase().includes(keyword) ||
      card.author.toLowerCase().includes(keyword) ||
      (card.location || "").toLowerCase().includes(keyword);

    const tagMatched =
      activeTags.value.length === 0 || activeTags.value.includes(card.tag);

    const campusMatched =
      !card.campus || !selectedCampus.value || card.campus === selectedCampus.value;

    return keywordMatched && tagMatched && campusMatched;
  });
});

// ===== 用户交互 =====
function toggleCampusMenu() {
  campusMenuOpen.value = !campusMenuOpen.value;
}

function pickCampus(campus) {
  selectedCampus.value = campus;
  campusMenuOpen.value = false;
}

// ===== 导航函数 =====
watch([activeTab, searchKeyword, activeTags], () => {
  sessionStorage.setItem("homeViewState", JSON.stringify({
    tab: activeTab.value,
    search: searchKeyword.value.trim(),
    tags: activeTags.value,
  }));
});

function navigateWithLoginCheck(path) {
  if (!isLoggedIn.value) {
    loginPromptDialog.visible = true;
    loginPromptDialog.message = "此操作需要先登录，请登录后重试。";
    return;
  }
  router.push(path);
}

function goRoute(path) {
  navigateWithLoginCheck(path);
}

function handleLoginPromptConfirm() {
  loginPromptDialog.visible = false;
  router.push("/auth");
}

function goUserEntry() {
  router.push(isLoggedIn.value ? "/profile" : "/auth");
}

// 将当前状态同步到 URL query
function syncStateToUrl() {
  const query = { ...route.query };
  query.tab = activeTab.value;
  if (searchKeyword.value.trim()) {
    query.search = searchKeyword.value.trim();
  } else {
    delete query.search;
  }
  if (activeTags.value.length > 0) {
    query.tags = activeTags.value.join(",");
  } else {
    delete query.tags;
  }
  router.replace({ query });
}

let searchSyncTimer = null;
function onSearchInput(keyword) {
  searchKeyword.value = keyword;
  clearTimeout(searchSyncTimer);
  searchSyncTimer = setTimeout(syncStateToUrl, 400);
}

function toggleFilter() {
  filterOpen.value = !filterOpen.value;
}

function toggleTag(tag) {
  if (activeTags.value.includes(tag)) {
    activeTags.value = activeTags.value.filter((item) => item !== tag);
  } else {
    activeTags.value = [...activeTags.value, tag];
  }
  syncStateToUrl();
}

async function switchTab(tab) {
  activeTab.value = tab;
  syncStateToUrl();
}

async function toggleFavorite(card) {
  await handleToggleFavorite(card);
}

async function toggleLike(card) {
  await handleToggleLike(card);
}

// ===== 生命周期钩子 =====
let unsubWs = null;

onMounted(async () => {
  syncUserState();
  await validateToken();
  window.addEventListener("storage", syncUserState);
  fetchData();
  fetchUnreadCount();
  checkReviewReminders();

  unsubWs = onWebSocketMessage(({ type, data }) => {
    if (type === "unread-count") {
      hasUnreadMessages.value = (data?.unreadCount || 0) > 0;
    }
  });
});

onUnmounted(() => {
  window.removeEventListener("storage", syncUserState);
  clearTimeout(searchSyncTimer);
  if (unsubWs) unsubWs();
});
</script>

<template>
  <main class="home-page">
    <header class="top-nav">
      <PageHeader title="CampusHub" :show-search="false">
        <template #extra>
          <div class="campus-selector">
            <p class="nav-caption">当前校区</p>
            <button
              class="select-trigger"
              type="button"
              @click="toggleCampusMenu"
            >
              <span>{{ selectedCampus }}</span>
              <span
                :class="['triangle', { 'triangle--open': campusMenuOpen }]"
                aria-hidden="true"
              ></span>
            </button>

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
          </div>

          <div class="quick-nav">
            <button
              v-for="item in navItems"
              :key="item.key"
              class="icon-entry"
              type="button"
              @click="goRoute(item.route)"
            >
              <span class="icon-wrap">
                <component :is="item.icon" size="22" fill="currentColor" class="nav-icon" />
                <span v-if="item.key === 'message' && hasUnreadMessages" class="unread-dot"></span>
              </span>
              <span class="icon-label">{{ item.label }}</span>
            </button>

            <button class="user-entry" type="button" @click="goUserEntry">
              <template v-if="isLoggedIn">
                <img
                  v-if="userProfile.avatarUrl"
                  :src="userProfile.avatarUrl"
                  alt="用户头像"
                  class="user-avatar"
                />
                <span v-else class="user-avatar user-avatar--fallback">{{
                  userProfile.nickname.slice(0, 1)
                }}</span>
                <span class="icon-label">{{ userProfile.nickname }}</span>
              </template>
              <template v-else>
                <span class="login-pill">登录/注册</span>
              </template>
            </button>
          </div>
        </template>
      </PageHeader>
    </header>

    <section ref="contentBoard" class="content-board">
      <div class="search-row">
        <div class="search-input-box">
          <SearchInput
            v-model="searchKeyword"
            placeholder="搜索需求、咨询、用户或地点"
            @input="onSearchInput"
          />
        </div>
        <button class="secondary-button" type="button" @click="toggleFilter">
          筛选
        </button>
        <button
          class="primary-button"
          type="button"
          @click="goRoute('/publish')"
        >
          发布
        </button>
      </div>

      <transition name="dropdown">
        <div v-if="filterOpen" class="tag-row">
          <button
            v-for="tag in filterTags"
            :key="tag"
            :class="[
              'tag-chip',
              { 'tag-chip--active': activeTags.includes(tag) },
            ]"
            type="button"
            @click="toggleTag(tag)"
          >
            {{ tag }}
          </button>
        </div>
      </transition>

      <div class="filter-bar">
        <div class="tab-row">
          <button
            :class="[
              'tab-button',
              { 'tab-button--active': activeTab === 'help' },
            ]"
            type="button"
            @click="switchTab('help')"
          >
            校园互助
          </button>
          <button
            :class="[
              'tab-button',
              { 'tab-button--active': activeTab === 'info' },
            ]"
            type="button"
            @click="switchTab('info')"
          >
            校园咨询
          </button>
        </div>

        <div v-if="activeTab === 'help'" class="status-filter-row">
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
      </div>

      <div v-if="filteredCards.length > 0" class="card-grid">
        <ContentCard
          v-for="card in filteredCards"
          :key="card.id"
          :item="card"
          @click="goToDetail"
          @toggleFavorite="toggleFavorite"
          @toggleLike="toggleLike"
          @authorClick="goToAuthorSpace"
        />
      </div>

      <div v-else class="empty-state">暂时没有内容</div>
    </section>

    <BackToTop scroll-target=".content-board" />

    <!-- 登录提示对话框 -->
    <div v-if="loginPromptDialog.visible" class="dialog-overlay">
      <div class="dialog-box">
        <h2>提示</h2>
        <p>{{ loginPromptDialog.message }}</p>
        <div class="dialog-actions">
          <button class="primary-button" @click="handleLoginPromptConfirm">
            前往登录
          </button>
          <button
            class="secondary-button"
            @click="loginPromptDialog.visible = false"
          >
            取消
          </button>
        </div>
      </div>
    </div>
  </main>
</template>

<style scoped>
.home-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--bg-page);
}

.top-nav {
  flex-shrink: 0;
  padding: 16px 24px;
  background: var(--bg-card);
  border-bottom: 1px solid var(--line-default);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  z-index: 10;
}

.top-nav :deep(.page-header) {
  width: 100%;
  margin-bottom: 0;
}

.content-board {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
  padding: 20px 24px 32px;
  max-width: min(1180px, 100%);
  margin: 0 auto;
  width: 100%;
}

.campus-selector {
  display: flex;
  align-items: center;
  gap: 8px;
  position: relative;
}

.nav-caption {
  margin: 0;
  color: var(--color-text);
  font-weight: 600;
  font-size: 0.9rem;
}

.select-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 12px;
  background: var(--color-primary-soft);
  border: 1px solid var(--line-default);
  border-radius: 8px;
  color: var(--color-primary-hover);
  cursor: pointer;
  font-weight: 600;
  font-size: 0.9rem;
  min-width: 120px;
  transition: all 0.2s ease;
}

.select-trigger:hover {
  background: var(--color-primary);
  color: var(--text-inverse);
}

.triangle {
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 6px solid currentColor;
  transition: transform 0.18s ease;
}

.triangle--open {
  transform: rotate(180deg);
}

.campus-menu {
  position: absolute;
  top: 100%;
  left: 0;
  margin-top: 8px;
  z-index: 10;
  background: var(--bg-card);
  border: 1px solid var(--line-default);
  border-radius: 12px;
  box-shadow: var(--shadow-card);
  overflow: hidden;
  min-width: 140px;
}

.campus-option {
  display: block;
  width: 100%;
  padding: 12px 16px;
  border: 0;
  background: transparent;
  color: var(--color-heading);
  cursor: pointer;
  text-align: left;
  font-size: 0.9rem;
  transition: background 0.2s ease;
}

.campus-option:hover {
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
}

.quick-nav {
  display: flex;
  align-items: center;
  gap: 8px;
}

.icon-entry {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  background: transparent;
  border: 0;
  cursor: pointer;
  color: var(--color-text);
  font-size: 0.75rem;
  transition: color 0.2s ease;
}

.icon-entry:hover {
  color: var(--color-primary-hover);
}

.nav-icon {
  color: inherit;
}

.icon-wrap {
  position: relative;
  display: inline-flex;
}

.unread-dot {
  position: absolute;
  top: -2px;
  right: -4px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--error);
  border: 1.5px solid var(--bg-card);
}

.icon-label {
  font-weight: 600;
}

.user-entry {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  background: transparent;
  border: 0;
  cursor: pointer;
  color: var(--color-text);
  font-size: 0.75rem;
  transition: color 0.2s ease;
}

.user-entry:hover {
  color: var(--color-primary-hover);
}

.login-pill {
  padding: 6px 12px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border-radius: 999px;
  font-weight: 600;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--line-default);
}

.user-avatar--fallback {
  display: grid;
  place-items: center;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-weight: 700;
}

.search-row {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 12px;
}

.search-input-box {
  flex: 1;
}

.search-row .primary-button,
.search-row .secondary-button {
  width: 100px;
  height: 44px;
}

.primary-button,
.secondary-button {
  min-height: 48px;
  border: 0;
  border-radius: 999px;
  font-size: 0.95rem;
  font-weight: 700;
  cursor: pointer;
  padding: 0 18px;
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

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.tag-chip {
  border: 1px solid var(--line-default);
  background: var(--bg-card);
  border-radius: 999px;
  padding: 6px 12px;
  font-size: 0.85rem;
  color: var(--color-heading);
  cursor: pointer;
}

.tag-chip--active {
  color: var(--text-inverse);
  border-color: var(--color-primary-hover);
  background: var(--color-primary);
}

.status-filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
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

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--line-default);
  padding-bottom: 12px;
  margin-bottom: 16px;
  gap: 12px;
}

.tab-row {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.tab-button {
  padding: 8px 16px;
  border: 0;
  background: transparent;
  color: var(--color-text);
  font-weight: 600;
  font-size: 0.95rem;
  cursor: pointer;
  border-bottom: 3px solid transparent;
  transition: all 0.18s ease;
}

.tab-button--active {
  color: var(--color-primary);
  border-bottom-color: var(--color-primary);
}

.card-grid {
  column-count: auto;
  column-width: 320px;
  column-gap: 16px;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--color-text);
  font-size: 1rem;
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

.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: grid;
  place-items: center;
  z-index: 1000;
  padding: 20px;
}

.dialog-box {
  background: var(--bg-card);
  border: 1px solid var(--line-default);
  border-radius: 16px;
  padding: 24px;
  max-width: 400px;
  box-shadow: 0 10px 32px rgba(0, 0, 0, 0.2);
}

.dialog-box h2 {
  margin: 0 0 12px;
  color: var(--color-heading);
  font-size: 1.2rem;
}

.dialog-box p {
  margin: 0 0 20px;
  color: var(--color-text);
  line-height: 1.5;
}

.dialog-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.dialog-actions .primary-button,
.dialog-actions .secondary-button {
  min-height: 44px;
}

@media (max-width: 960px) {
  .top-nav {
    align-items: stretch;
    flex-direction: column;
  }

  .quick-nav {
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .card-grid {
    column-width: 100%;
    column-count: 1;
  }
}

@media (max-width: 680px) {
  .content-board {
    padding: 14px;
  }

  .search-row {
    flex-direction: column;
  }
}
</style>
