<!--
  UserManagementView - 用户管理页面
  功能说明：
  - 搜索框：按学号、用户ID或昵称搜索
  - 用户列表：显示用户信息和操作按钮
  - 管理功能：封禁、解除封禁、限制、解除限制
-->

<script setup>
import { ref, computed, onMounted } from "vue";
import { Search, Harm, Protect, Alarm } from "@icon-park/vue-next";
import { toChineseStatus } from "@/utils/statusConverter";
import { useRouter } from "vue-router";
import { getUserList, updateUserStatus } from "@/services/adminApi";
import { getUserMe } from "@/services/userApi";
import { useDialog } from "../composables/useDialog";

const { toast, confirm } = useDialog();

const router = useRouter();

// ===== 页面状态 =====
const searchQuery = ref("");
const users = ref([]);
const loading = ref(false);
const error = ref(null);
const totalUsers = ref(0);
const currentPage = ref(1);
const pageSize = 20;
const currentUserId = ref(null); // 当前登录用户的ID

// ===== 管理菜单状态 =====
const showMenuId = ref(null); // 显示菜单的用户ID
const confirmAction = ref(null); // 确认对话框状态：{ action, userId, userName }

// ===== 计算属性 =====
const canManageUser = (userId) => {
  return currentUserId.value && currentUserId.value !== userId;
};

// ===== 搜索函数 =====
async function handleSearch() {
  currentPage.value = 1;
  await fetchUsers();
}

// ===== 获取用户列表 =====
async function fetchUsers() {
  loading.value = true;
  error.value = null;
  try {
    const res = await getUserList({
      search: searchQuery.value,
      page: currentPage.value,
      pageSize,
    });
    const data = res.data || res;
    users.value = data.items || [];
    totalUsers.value = data.total || 0;
  } catch (err) {
    error.value = err instanceof Error ? err.message : "加载用户列表失败";
  } finally {
    loading.value = false;
  }
}

// ===== 管理操作 =====
function openMenu(userId) {
  if (showMenuId.value === userId) {
    showMenuId.value = null; // 已打开则关闭
  } else {
    showMenuId.value = userId; // 未打开则打开
  }
}

function closeMenu() {
  showMenuId.value = null;
}

function showConfirm(action, userId, userName) {
  closeMenu();
  const actionTexts = {
    ban: "封禁",
    unban: "解除封禁",
    restrict: "限制",
    unrestrict: "解除限制",
  };
  confirmAction.value = {
    action,
    userId,
    userName,
    text: actionTexts[action],
  };
}

async function handleConfirm() {
  if (!confirmAction.value) return;

  const { action, userId } = confirmAction.value;
  try {
    await updateUserStatus(userId, action);
    toast("操作成功", "success");
    confirmAction.value = null;
    await fetchUsers();
  } catch (err) {
    const message = err instanceof Error ? err.message : "操作失败";
    if (message.includes("该状态")) {
      toast("操作失败，用户已处于该状态", "error");
    } else {
      toast("操作失败", "error");
    }
    confirmAction.value = null;
  }
}

function cancelConfirm() {
  confirmAction.value = null;
}

// ===== 导航函数 =====
function goToUserSpace(userId) {
  router.push(`/personal-space/${userId}`);
}

// ===== 生命周期 =====
onMounted(async () => {
  try {
    const res = await getUserMe();
    currentUserId.value = res.data?.userId || null;
  } catch (err) {
    console.error("获取当前用户信息失败:", err);
  }
  fetchUsers();
});
</script>

<template>
  <div class="user-management">
    <!-- 搜索框 -->
    <div class="search-section">
      <div class="search-box">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="按学号、用户ID或昵称搜索..."
          class="search-input"
          @keyup.enter="handleSearch"
        />
        <button class="search-btn" @click="handleSearch"><Search size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 搜索</button>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <p>加载中...</p>
    </div>

    <!-- 错误状态 -->
    <div v-else-if="error" class="error-state">
      <p>{{ error }}</p>
      <button @click="fetchUsers" class="primary-button">重试</button>
    </div>

    <!-- 用户列表 -->
    <div v-else class="users-list">
      <div v-if="users.length === 0" class="empty-state">
        <p>暂无用户数据</p>
      </div>

      <div v-else class="list-header">
        <span class="col-avatar">头像</span>
        <span class="col-name">昵称</span>
        <span class="col-id">学号</span>
        <span class="col-campus">校区</span>
        <span class="col-credit">信用分数</span>
        <span class="col-status">状态</span>
        <span class="col-actions">操作</span>
      </div>

      <div v-for="user in users" :key="user.userId" class="user-item">
        <div class="col-avatar">
          <div class="avatar">{{ user.nickname?.slice(0, 1) || "U" }}</div>
        </div>

        <div class="col-name">
          <span class="user-name">{{ user.nickname }}</span>
        </div>

        <div class="col-id">{{ user.studentId }}</div>

        <div class="col-campus">{{ user.campus }}</div>

        <div class="col-credit">
          <span class="credit-score">{{ user.creditScore }}</span>
        </div>

        <div class="col-status">
          <span :class="['status-badge', `status-${user.status || 'normal'}`]">
            {{ toChineseStatus(user.status || 'normal') }}
          </span>
          <span
            v-if="user.pendingStatus"
            class="pending-status-hint"
            :title="'待生效: ' + toChineseStatus(user.pendingStatus)"
          >
            待{{ toChineseStatus(user.pendingStatus) }}
          </span>
        </div>

        <div class="col-actions">
          <button
            class="action-btn detail-btn"
            @click="goToUserSpace(user.userId)"
          >
            查看详情
          </button>
          <div class="menu-wrapper">
            <button
              class="action-btn manage-btn"
              @click="openMenu(user.userId)"
              :disabled="!canManageUser(user.userId)"
              :title="!canManageUser(user.userId) ? '无法管理自己' : '点击管理用户'"
            >
              ⋮ 管理
            </button>
            <div
              v-if="showMenuId === user.userId && canManageUser(user.userId)"
              class="action-menu"
              @click.stop
            >
              <template v-if="user.status === 'banned'">
                <button @click="showConfirm('unban', user.userId, user.nickname)">
                  <Protect size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 解除封禁
                </button>
              </template>
              <template v-else-if="user.status === 'restricted'">
                <button @click="showConfirm('unrestrict', user.userId, user.nickname)">
                  <Protect size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 解除限制
                </button>
              </template>
              <template v-else>
                <button @click="showConfirm('ban', user.userId, user.nickname)">
                  <Harm size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 封禁用户
                </button>
                <button @click="showConfirm('restrict', user.userId, user.nickname)">
                  <Alarm size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 限制用户
                </button>
              </template>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 确认对话框 -->
    <div v-if="confirmAction" class="modal-overlay" @click="cancelConfirm">
      <div class="modal-content" @click.stop>
        <div class="modal-header">
          <h3>确认操作</h3>
        </div>
        <div class="modal-body">
          <p>你确定要{{ confirmAction.text }}该用户吗？</p>
          <p class="user-info">用户：{{ confirmAction.userName }}</p>
        </div>
        <div class="modal-footer">
          <button class="btn-cancel" @click="cancelConfirm">取消</button>
          <button class="btn-confirm" @click="handleConfirm">确认</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.user-management {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 搜索框 */
.search-section {
  padding: 20px;
  background: var(--bg-secondary);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.search-box {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  flex: 1;
  padding: 12px 16px;
  border: 2px solid var(--line-default);
  border-radius: 8px;
  font-size: 0.95rem;
  outline: none;
  transition: all 0.3s;
}

.search-input:focus {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px var(--color-primary-soft);
}

.search-btn {
  padding: 12px 24px;
  background: var(--color-primary);
  color: white;
  border: none;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
  white-space: nowrap;
}

.search-btn:hover {
  background: var(--color-primary-dark);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.col-status {
  display: flex;
  align-items: center;
}

/* 状态显示 */
.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 300px;
  gap: 16px;
  padding: 40px 20px;
  text-align: center;
}

.loading-state p,
.error-state p {
  color: var(--color-text-soft);
  font-size: 1rem;
}

/* 用户列表 */
.users-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: var(--bg-secondary);
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  color: var(--color-text-soft);
}

.list-header {
  display: grid;
  grid-template-columns: 50px 120px 120px 100px 120px 80px 1fr;
  gap: 16px;
  padding: 16px;
  background: var(--bg-soft);
  border-radius: 8px;
  font-weight: 600;
  font-size: 0.9rem;
  color: var(--color-text-soft);
  text-align: left;
  border-bottom: 2px solid var(--line-default);
}

.user-item {
  display: grid;
  grid-template-columns: 50px 120px 120px 100px 120px 80px 1fr;
  gap: 16px;
  align-items: center;
  padding: 16px;
  background: white;
  border-radius: 8px;
  transition: all 0.3s;
  border: 1px solid var(--line-soft);
}

.user-item:hover {
  background: var(--bg-soft);
  border-color: var(--color-primary-soft);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.col-avatar {
  display: flex;
  justify-content: center;
}

.avatar {
  width: 40px;
  height: 40px;
  background: var(--color-primary);
  color: white;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
}

.col-name {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-name {
  font-weight: 600;
  color: var(--color-text);
}

.status-badge {
  font-size: 0.75rem;
  padding: 4px 8px;
  border-radius: 4px;
  font-weight: 600;
  white-space: nowrap;
}

.pending-status-hint {
  display: inline-block;
  margin-left: 6px;
  font-size: 0.7rem;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
  white-space: nowrap;
  color: #b45309;
  background: rgba(251, 191, 36, 0.15);
  border: 1px dashed #f59e0b;
}

.status-normal {
  background: rgba(18, 183, 106, 0.1);
  color: #12b76a;
}

.status-banned {
  background: rgba(255, 77, 79, 0.1);
  color: #ff4d4f;
}

.status-restricted {
  background: rgba(250, 173, 20, 0.1);
  color: #faad14;
}

.col-id,
.col-campus {
  color: var(--color-text-soft);
  font-size: 0.95rem;
}

.credit-score {
  font-weight: 700;
  color: var(--color-primary);
  font-size: 1rem;
}

.col-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.action-btn {
  padding: 8px 12px;
  border: 1px solid var(--line-default);
  border-radius: 6px;
  background: white;
  color: var(--color-text);
  font-size: 0.85rem;
  cursor: pointer;
  transition: all 0.3s;
  white-space: nowrap;
}

.detail-btn:hover {
  color: var(--color-primary);
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}

.manage-btn {
  position: relative;
}

.manage-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.menu-wrapper {
  position: relative;
}

.action-menu {
  position: absolute;
  top: 100%;
  right: 0;
  background: white;
  border: 1px solid var(--line-default);
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  z-index: 1000;
  min-width: 160px;
  overflow: hidden;
}

.action-menu button {
  display: block;
  width: 100%;
  padding: 12px 16px;
  background: transparent;
  border: none;
  text-align: left;
  color: var(--color-text);
  cursor: pointer;
  font-size: 0.9rem;
  transition: all 0.3s;
}

.action-menu button:hover {
  background: var(--bg-soft);
  color: var(--color-primary);
}

.action-menu button + button {
  border-top: 1px solid var(--line-soft);
}

/* 模态框 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.modal-content {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  max-width: 400px;
  width: 90%;
  animation: slideIn 0.3s ease-out;
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.modal-header {
  padding: 20px;
  border-bottom: 1px solid var(--line-default);
}

.modal-header h3 {
  margin: 0;
  font-size: 1.1rem;
  color: var(--color-text);
}

.modal-body {
  padding: 20px;
}

.modal-body p {
  margin: 0 0 12px;
  color: var(--color-text);
}

.user-info {
  color: var(--color-text-soft);
  font-size: 0.9rem;
  font-weight: 600;
}

.modal-footer {
  display: flex;
  gap: 12px;
  padding: 20px;
  border-top: 1px solid var(--line-default);
  justify-content: flex-end;
}

.btn-cancel,
.btn-confirm {
  padding: 10px 20px;
  border: none;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-cancel {
  background: var(--bg-soft);
  color: var(--color-text);
}

.btn-cancel:hover {
  background: var(--line-default);
}

.btn-confirm {
  background: var(--color-primary);
  color: white;
}

.btn-confirm:hover {
  background: var(--color-primary-dark);
}

@media (max-width: 1024px) {
  .list-header,
  .user-item {
    grid-template-columns: 40px 100px 100px 80px 100px 70px 1fr;
  }
}

@media (max-width: 768px) {
  .search-box {
    flex-direction: column;
  }

  .search-input,
  .search-btn {
    width: 100%;
  }

  .list-header,
  .user-item {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .col-actions {
    justify-content: flex-start;
  }
}
</style>
