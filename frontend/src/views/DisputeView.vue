<script setup>
import { useRouter } from "vue-router";
import PageLayout from "../components/PageLayout.vue";
import PageHeader from "../components/PageHeader.vue";
import DisputeCard from "../components/DisputeCard.vue";
import BackToTop from "../components/BackToTop.vue";
import { useDisputes } from "../composables/useDisputes";

const router = useRouter();
const { activeTab, displayStatus, searchKeyword, disputes, loading, error } =
  useDisputes();

const goToDetail = (id) => {
  router.push(`/disputes/${id}`);
};
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <section class="glass-card">
        <PageHeader
          title="纠纷中心"
          description="维护校园公正，解决交易矛盾"
          v-model="searchKeyword"
          placeholder="搜索纠纷标题、描述或ID..."
        />

        <div v-if="loading" class="state-placeholder">
          <div class="loader"></div>
          <p>正在拉取纠纷记录...</p>
        </div>

        <div v-else-if="error" class="state-placeholder error">
          <p>{{ error }}</p>
        </div>

        <template v-else>
          <div class="filter-bar">
            <div class="chip-row">
              <button
                :class="['chip', { 'chip--active': activeTab === 'all' }]"
                @click="activeTab = 'all'"
              >
                全部纠纷
              </button>
              <button
                :class="['chip', { 'chip--active': activeTab === 'my' }]"
                @click="activeTab = 'my'"
              >
                我的纠纷
              </button>
            </div>
            <div class="chip-row">
              <button
                :class="['chip', { 'chip--active': displayStatus === 'ongoing' }]"
                @click="displayStatus = 'ongoing'"
              >
                进行中
              </button>
              <button
                :class="['chip', { 'chip--active': displayStatus === 'ended' }]"
                @click="displayStatus = 'ended'"
              >
                已结束
              </button>
            </div>
          </div>

          <div v-if="disputes.length === 0" class="state-placeholder empty">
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
        </template>
      </section>
    </section>
    <BackToTop />
  </PageLayout>
</template>

<style scoped>
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: -8px;
  margin-bottom: 16px;
}

.dispute-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.state-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  color: var(--color-text);
}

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
