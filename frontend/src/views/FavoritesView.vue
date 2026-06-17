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
import PageLayout from "../components/PageLayout.vue";
import ContentCard from "../components/ContentCard.vue";
import PageHeader from "../components/PageHeader.vue";
import BackToTop from "../components/BackToTop.vue";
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
  <PageLayout to="/home">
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
    <BackToTop />
  </PageLayout>
</template>

<style scoped>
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

.card-grid {
  margin-top: 14px;
  column-count: auto;
  column-width: 220px;
  column-gap: 16px;
}

.empty-tip {
  text-align: center;
  color: var(--color-text);
  padding: 24px 0;
  font-size: 0.95rem;
}

.chip-row {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

@media (max-width: 768px) {
  .card-grid {
    column-width: 100%;
    column-count: 1;
  }
}
</style>
