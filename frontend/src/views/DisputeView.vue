<script setup>
import { useRouter } from "vue-router";
import BackFloating from "../components/BackFloating.vue";
import DisputeCard from "../components/DisputeCard.vue";
import SearchInput from "../components/SearchInput.vue";
import { useDisputes } from "../composables/useDisputes";

const router = useRouter();
const { activeTab, displayStatus, searchKeyword, disputes, loading, error } =
  useDisputes();

const goToDetail = (id) => {
  router.push(`/disputes/${id}`);
};

const handleSearch = () => {
  // 搜索由 watch 自动触发
};
</script>

<template>
  <main class="dispute-view">
    <BackFloating to="/home" />
    <div class="view-container">
      <header class="view-header">
        <h1>纠纷中心</h1>
        <p class="subtitle">维护校园公正，解决交易矛盾</p>
      </header>

      <!-- 搜索框 -->
      <div class="search-section">
        <SearchInput
          v-model="searchKeyword"
          placeholder="搜索纠纷标题、描述或ID..."
          @search="handleSearch"
        />
      </div>

      <!-- 顶部选项卡导航 -->
      <nav class="dispute-tabs">
        <button
          :class="['tab-item', { active: activeTab === 'my' }]"
          @click="activeTab = 'my'"
        >
          我的纠纷
        </button>
        <button
          :class="['tab-item', { active: activeTab === 'all' }]"
          @click="activeTab = 'all'"
        >
          全部纠纷
        </button>
      </nav>

      <!-- 状态筛选 -->
      <div class="status-filter">
        <button
          :class="['filter-btn', { active: displayStatus === 'ongoing' }]"
          @click="displayStatus = 'ongoing'"
        >
          进行中
        </button>
        <button
          :class="['filter-btn', { active: displayStatus === 'ended' }]"
          @click="displayStatus = 'ended'"
        >
          已结束
        </button>
      </div>

      <!-- 列表内容区 -->
      <div v-if="loading" class="state-placeholder">
        <div class="loader"></div>
        <p>正在拉取纠纷记录...</p>
      </div>

      <div v-else-if="error" class="state-placeholder error">
        <p>{{ error }}</p>
      </div>

      <div v-else-if="disputes.length === 0" class="state-placeholder empty">
        <p>暂无相关纠纷记录</p>
      </div>

      <section v-else class="dispute-list">
        <DisputeCard
          v-for="dispute in disputes"
          :key="dispute.disputeId"
          :dispute="dispute"
          @click="goToDetail(dispute.disputeId)"
        />
      </section>
    </div>
  </main>
</template>

<style scoped>
.dispute-view {
  min-height: 100vh;
  padding: 40px 20px;
  background:
    radial-gradient(
      circle at top left,
      var(--surface-glow-top),
      transparent 30%
    ),
    linear-gradient(
      160deg,
      var(--surface-gradient-start) 0%,
      var(--surface-gradient-end) 100%
    );
}

.view-container {
  max-width: 800px;
  margin: 0 auto;
}

.view-header {
  margin-bottom: 32px;
  text-align: center;
}

.view-header h1 {
  font-size: 2.2rem;
  font-weight: 800;
  color: var(--color-heading);
  margin-bottom: 8px;
}

.subtitle {
  color: var(--color-text);
  font-size: 1.1rem;
}

/* 搜索框样式 */
.search-section {
  margin-bottom: 20px;
}

/* 选项卡样式 */
.dispute-tabs {
  display: flex;
  background: var(--surface-card-translucent);
  padding: 6px;
  border-radius: 16px;
  border: 1px solid var(--color-border);
  margin-bottom: 16px;
}

.tab-item {
  flex: 1;
  padding: 12px;
  border: none;
  background: transparent;
  border-radius: 12px;
  font-weight: 600;
  color: var(--color-text);
  cursor: pointer;
  transition: all 0.3s ease;
}

.tab-item.active {
  background: var(--color-primary);
  color: white;
  box-shadow: 0 4px 12px var(--color-primary-soft);
}

/* 状态筛选样式 */
.status-filter {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.filter-btn {
  padding: 10px 16px;
  border: 2px solid var(--color-border);
  background: transparent;
  border-radius: 12px;
  font-weight: 600;
  color: var(--color-text);
  cursor: pointer;
  transition: all 0.3s ease;
}

.filter-btn.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: white;
}

.filter-btn:hover:not(.active) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.state-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 300px;
  color: var(--color-text);
}

/* 简单的 CSS 加载器 */
.loader {
  width: 40px;
  height: 40px;
  border: 4px solid var(--color-border);
  border-top-color: var(--color-primary);
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 16px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
