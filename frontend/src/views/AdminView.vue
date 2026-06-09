<!--
  AdminView - 管理员后台主页面
  功能说明：
  - 提供管理员导航栏
  - 支持用户管理、纠纷/举报管理功能
-->

<script setup>
import { ref, computed } from "vue";
import { useRoute } from "vue-router";
import { Config, Peoples, BalanceTwo } from "@icon-park/vue-next";
import BackFloating from "../components/BackFloating.vue";
import UserManagementView from "./UserManagementView.vue";
import DisputeManagementView from "./DisputeManagementView.vue";

const route = useRoute();

// 当前活跃的管理页面
const activeTab = ref(route.query.tab || "users");

function switchTab(tab) {
  activeTab.value = tab;
}

const tabTitle = computed(() => {
  const titles = {
    users: "用户管理",
    disputes: "投诉/举报管理",
  };
  return titles[activeTab.value] || "管理中心";
});
</script>

<template>
  <main class="design-page">
    <BackFloating to="/profile" />
    <section class="design-shell">
      <!-- 管理导航栏 -->
      <nav class="admin-navbar">
        <div class="navbar-brand">
          <Config class="brand-icon" size="28" fill="currentColor" />
          <h1 class="brand-title">管理中心</h1>
        </div>

        <div class="nav-tabs">
          <button
            :class="['nav-tab', { active: activeTab === 'users' }]"
            @click="switchTab('users')"
          >
            <Peoples class="tab-icon" size="18" fill="currentColor" />
            用户管理
          </button>
          <button
            :class="['nav-tab', { active: activeTab === 'disputes' }]"
            @click="switchTab('disputes')"
          >
            <BalanceTwo class="tab-icon" size="18" fill="currentColor" />
            投诉/举报管理
          </button>
        </div>
      </nav>

      <!-- 内容区 -->
      <div class="admin-content">
        <UserManagementView v-show="activeTab === 'users'" />
        <DisputeManagementView v-show="activeTab === 'disputes'" />
      </div>
    </section>
  </main>
</template>

<style scoped>
.design-page {
  display: flex;
  align-items: stretch;
  justify-content: center;
  min-height: 100vh;
  background: linear-gradient(
    135deg,
    var(--bg-primary) 0%,
    var(--bg-secondary) 100%
  );
  padding: 0;
  margin: 0;
}

.design-shell {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: 1400px;
  background: var(--bg-primary);
  box-shadow: 0 0 60px rgba(0, 0, 0, 0.1);
  min-height: 100vh;
}

/* 管理导航栏 */
.admin-navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 32px;
  background: linear-gradient(135deg, var(--color-primary), #6a11cb);
  color: white;
  border-bottom: 2px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
}

.navbar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-icon {
  flex-shrink: 0;
  transform: translateY(2.5px);
}

.tab-icon {
  flex-shrink: 0;
  transform: translateY(2.5px);
}

.brand-title {
  font-size: 1.6rem;
  font-weight: 800;
  margin: 0;
  letter-spacing: 0.5px;
}

.nav-tabs {
  display: flex;
  gap: 8px;
}

.nav-tab {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  color: white;
  font-weight: 600;
  font-size: 0.95rem;
  cursor: pointer;
  transition: all 0.3s;
  backdrop-filter: blur(4px);
}

.nav-tab:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

.nav-tab.active {
  background: white;
  color: var(--color-primary);
  border-color: white;
}

.tab-icon {
  font-size: 1.1rem;
}

/* 内容区 */
.admin-content {
  flex: 1;
  padding: 32px;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .admin-navbar {
    flex-direction: column;
    gap: 16px;
  }

  .nav-tabs {
    width: 100%;
  }

  .nav-tab {
    flex: 1;
    justify-content: center;
  }

  .admin-content {
    padding: 16px;
  }
}
</style>
