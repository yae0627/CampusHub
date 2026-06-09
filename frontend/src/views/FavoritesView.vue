<!--
  FavoritesView - 收藏列表页
  功能说明：
  - 获取当前用户的收藏列表
  - 支持按类型分组展示：需求收藏和咨询收藏
  - 支持点击卡片进入详情页
  - 支持点击星标取消收藏
  - 显示收藏内容的不同元数据：需求类显示报酬和地点，咨询类显示浏览、点赞、评论数
  - 加载状态和错误状态处理
-->

<script setup>
import { onMounted } from "vue";
import { useRouter, useRoute } from "vue-router";
import BackFloating from "../components/BackFloating.vue";
import ContentCard from "../components/ContentCard.vue";
import PageHeader from "../components/PageHeader.vue";
import { useContentActions } from "../composables/useContentActions";
import { useFavorites } from "../composables/useFavorites";

const router = useRouter();
const route = useRoute();
const {
  loading,
  error,
  notLoggedIn,
  activeTab,
  keyword,
  current,
  fetchFavorites,
} = useFavorites();

const { goToDetail, handleToggleFavorite, handleToggleLike, goToAuthorSpace } =
  useContentActions();

function goLogin() {
  router.push("/auth");
}

async function toggleFavorite(card) {
  const success = await handleToggleFavorite(card);
  if (success && !card.favorite) {
    // 如果取消了收藏，自动刷新列表以移除该项
    await fetchFavorites();
  }
}

async function toggleLike(card) {
  await handleToggleLike(card);
}

function switchTab(tab) {
  activeTab.value = tab;
  const query = { ...route.query, tab };
  router.replace({ query });
}

onMounted(() => {
  fetchFavorites();
});
</script>

<template>
  <main class="design-page">
    <BackFloating to="/home" />
    <section class="design-shell">
      <section class="glass-card">
        <PageHeader
          title="收藏"
          description="按需求收藏与咨询收藏分组查看"
          v-model="keyword"
          placeholder="搜索收藏的内容..."
        />

        <!-- 加载状态 -->
        <div v-if="loading" class="state-loading">
          <p>加载中...</p>
        </div>

        <!-- 未登录状态 -->
        <div v-else-if="notLoggedIn" class="state-error">
          <p>请先登录后访问收藏夹</p>
          <button class="primary-button" @click="goLogin">前往登录</button>
        </div>

        <!-- 错误状态 -->
        <div v-else-if="error" class="state-error">
          <p>{{ error }}</p>
          <button class="secondary-button" @click="fetchFavorites">重试</button>
        </div>

        <!-- 正常内容 -->
        <template v-else>
          <div class="chip-row">
            <button
              :class="['chip', { 'chip--active': activeTab === 'demand' }]"
              type="button"
              @click="switchTab('demand')"
            >
              需求收藏
            </button>
            <button
              :class="['chip', { 'chip--active': activeTab === 'info' }]"
              type="button"
              @click="switchTab('info')"
            >
              咨询收藏
            </button>
          </div>

          <!-- 收藏列表 -->
          <div v-if="current.length > 0" class="card-grid">
            <ContentCard
              v-for="item in current"
              :key="item.id"
              :item="item"
              @click="goToDetail"
              @toggleFavorite="toggleFavorite"
              @toggleLike="toggleLike"
              @authorClick="goToAuthorSpace"
            />
          </div>

          <!-- 空列表提示 -->
          <p v-if="current.length === 0" class="empty-tip">暂时还没有内容</p>
        </template>
      </section>
    </section>
  </main>
</template>

<style scoped>
/* 加载和错误状态样式 */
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

/* 收藏卡片网格 */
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
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  transition: all 0.2s ease;
}

.fav-card__star {
  border: 0;
  background: transparent;
  color: var(--warning);
  font-size: 1.1rem;
  cursor: pointer;
  padding: 0;
  transition:
    transform 0.2s ease,
    opacity 0.2s ease;
}

.fav-card__star:hover:not(:disabled) {
  transform: scale(1.2);
}

.fav-card__star:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.fav-card__title {
  margin: 10px 0 0;
  color: var(--color-heading);
  font-size: 1rem;
  font-weight: 600;
  line-height: 1.4;
}

.fav-card__meta {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 0.82rem;
  color: var(--color-text);
}

.fav-card__reward {
  color: var(--warning);
  font-weight: 700;
}

/* 空列表提示 */
.empty-tip {
  text-align: center;
  color: var(--color-text);
  padding: 24px 0;
  font-size: 0.95rem;
}

/* 标签页按钮样式 */
.chip-row {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
