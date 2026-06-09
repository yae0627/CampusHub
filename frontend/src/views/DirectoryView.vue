<script setup>
import { onMounted } from "vue";
import { useRouter } from "vue-router";
import BackFloating from "../components/BackFloating.vue";
import ContentCard from "../components/ContentCard.vue";
import OrderCard from "../components/OrderCard.vue";
import PageHeader from "../components/PageHeader.vue";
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
  <main class="design-page">
    <BackFloating to="/home" />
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
  </main>
</template>

<style scoped>
/* 状态提示 */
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

.tab-row {
  margin-top: 12px;
}

.card-grid {
  margin-top: 14px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 16px;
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

.cover {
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
.info-meta,
.order-meta {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.8rem;
}

.reward,
.amount {
  margin: 0;
  color: var(--color-primary-hover);
  font-weight: 700;
}

.meta-right,
.status-badge {
  color: var(--color-text);
  font-size: 0.75rem;
}

/* 页面特定样式已简化，通用样式由 ContentCard 提供 */

@media (max-width: 680px) {
  .card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
