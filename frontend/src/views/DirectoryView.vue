<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import PageLayout from "../components/PageLayout.vue";
import ContentCard from "../components/ContentCard.vue";
import OrderCard from "../components/OrderCard.vue";
import PageHeader from "../components/PageHeader.vue";
import BackToTop from "../components/BackToTop.vue";
import { useContentActions } from "../composables/useContentActions";
import { useDirectory } from "../composables/useDirectory";

const router = useRouter();
const {
  keyword,
  activeTab,
  loading,
  error,
  notLoggedIn,
  current,
  fetchDirectoryData,
  syncStateToUrl,
  statusFilter,
  filterTabs,
  setStatusFilter,
} = useDirectory();

const { goToDetail, handleToggleFavorite, handleToggleLike, goToAuthorSpace } =
  useContentActions();

function switchTab(tab) {
  activeTab.value = tab;
  syncStateToUrl();
}

let searchSyncTimer = null;
function onSearchInput() {
  clearTimeout(searchSyncTimer);
  searchSyncTimer = setTimeout(syncStateToUrl, 400);
}

onMounted(() => {
  fetchDirectoryData();
});

function goLogin() {
  router.push("/auth");
}

function handleGoDetail(item) {
  if (item.type === "order") {
    router.push(`/orders/${item.id}`);
  } else {
    goToDetail(item);
  }
}

async function toggleFavorite(card) {
  await handleToggleFavorite(card);
}

async function toggleLike(card) {
  await handleToggleLike(card);
}
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <section class="glass-card">
        <PageHeader
          title="目录"
          description="我的需求、我的咨询、我的订单统一检索"
          v-model="keyword"
          @input="onSearchInput"
        />

        <!-- 加载中 -->
        <div v-if="loading" class="state-loading">
          <p>加载中...</p>
        </div>

        <!-- 未登录状态 -->
        <div v-else-if="notLoggedIn" class="state-error">
          <p>请先登录后访问个人目录</p>
          <button class="primary-button" type="button" @click="goLogin">
            前往登录
          </button>
        </div>

        <!-- 错误状态 -->
        <div v-else-if="error" class="state-error">
          <p>{{ error }}</p>
          <button
            class="secondary-button"
            type="button"
            @click="fetchDirectoryData"
          >
            重试
          </button>
        </div>

        <!-- 内容区域 -->
        <template v-else>
          <div class="filter-bar">
            <div class="chip-row tab-row">
              <button
                :class="['chip', { 'chip--active': activeTab === 'demand' }]"
                type="button"
                @click="switchTab('demand')"
              >
                我的需求
              </button>
              <button
                :class="['chip', { 'chip--active': activeTab === 'info' }]"
                type="button"
                @click="switchTab('info')"
              >
                我的咨询
              </button>
              <button
                :class="['chip', { 'chip--active': activeTab === 'order' }]"
                type="button"
                @click="switchTab('order')"
              >
                我的订单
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
          </div>

          <div v-if="current.length === 0" class="state-empty">
            <p>暂时还没有内容</p>
          </div>

          <div v-else class="card-grid">
            <template v-for="item in current" :key="item.id">
              <OrderCard
                v-if="item.type === 'order'"
                :item="item"
                @click="handleGoDetail"
                @authorClick="goToAuthorSpace"
              />
              <ContentCard
                v-else
                :item="item"
                @click="handleGoDetail"
                @toggleFavorite="toggleFavorite"
                @toggleLike="toggleLike"
                @authorClick="goToAuthorSpace"
              />
            </template>
          </div>
        </template>
      </section>
    </section>
    <BackToTop />
  </PageLayout>
</template>

<style scoped>
.state-loading,
.state-error,
.state-empty {
  text-align: center;
  padding: 40px 20px;
  color: var(--color-text);
}

.state-error {
  display: grid;
  gap: 12px;
}

.filter-bar {
  margin-top: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.tab-row {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
  margin-top: 0;
}

.card-grid {
  margin-top: 14px;
  column-count: auto;
  column-width: 220px;
  column-gap: 16px;
}

@media (max-width: 680px) {
  .card-grid {
    column-width: 100%;
    column-count: 1;
  }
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
</style>
