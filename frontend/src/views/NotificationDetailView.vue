<script setup>
import { ref, computed, onMounted } from "vue";
import { useRouter, useRoute } from "vue-router";
import { TransactionOrder, Level, BalanceTwo, Config } from "@icon-park/vue-next";
import PageLayout from "../components/PageLayout.vue";
import PageHeader from "../components/PageHeader.vue";
import { useAuth } from "../composables/useAuth";
import messageApi from "../services/messageApi";

// ===== 路由和用户认证 =====
const router = useRouter();
const route = useRoute();
const { isLoggedIn } = useAuth();

// ===== 数据状态 =====
const notification = ref(null);
const allNotifications = ref([]);
const loading = ref(false);
const error = ref(null);
const notificationsListRef = ref(null);

// ===== 计算属性 =====
const NOTIF_TYPES = ["ORDER_NOTIFICATION", "CREDIT_NOTIFICATION", "CONFLICT_NOTIFICATION", "SYSTEM_NOTIFICATION"];
const idParam = computed(() => route.params.id);
const isTypeView = computed(() => NOTIF_TYPES.includes(idParam.value));

// 按类型筛选的通知列表（时间倒序）
const filteredNotifications = computed(() => {
  if (!allNotifications.value.length) return [];
  const targetType = isTypeView.value
    ? idParam.value
    : (notification.value?.type || "");
  return allNotifications.value
    .filter((n) => n.type === targetType)
    .sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));
});

function getTypeLabel(type) {
  const labels = {
    ORDER_NOTIFICATION: "订单通知",
    CREDIT_NOTIFICATION: "信用通知",
    CONFLICT_NOTIFICATION: "冲突通知",
    SYSTEM_NOTIFICATION: "系统通知",
  };
  return labels[type] || "系统通知";
}

function getTypeIcon(type) {
  const icons = {
    ORDER_NOTIFICATION: TransactionOrder,
    CREDIT_NOTIFICATION: Level,
    CONFLICT_NOTIFICATION: BalanceTwo,
    SYSTEM_NOTIFICATION: Config,
  };
  return icons[type] || Config;
}

// 根据 type + title 判断是否为信用分变动（纯系统通知展示）
function isCreditSystemNotification() {
  if (!notification.value) return false;
  return notification.value.type === "CREDIT_NOTIFICATION";
}

// 获取详情页链接
// relatedId 在不同类型下含义不同：ORDER_NOTIFICATION → orderId, CONFLICT_NOTIFICATION → disputeId/reportId
function getDetailLink() {
  if (!notification.value) return null;
  const { type, relatedId } = notification.value;

  if (type === "ORDER_NOTIFICATION" && relatedId) {
    return `/orders/${relatedId}`;
  }
  if (type === "CREDIT_NOTIFICATION") {
    return "/credit";
  }
  // CONFLICT_NOTIFICATION / SYSTEM_NOTIFICATION 无详情页链接
  return null;
}

function getActionButtonText() {
  if (!notification.value) return "查看详情";
  const { type } = notification.value;

  if (type === "ORDER_NOTIFICATION") return "查看订单";
  if (type === "CREDIT_NOTIFICATION") return "查看信用";
  return "查看详情";
}

// ===== 方法 =====
async function fetchNotification() {
  if (!isLoggedIn.value || !idParam.value) return;

  try {
    loading.value = true;
    const response = await messageApi.getNotifications();
    const allNotifs = response.data || [];
    allNotifications.value = allNotifs;

    if (isTypeView.value) {
      notification.value = null;
      // 进入类型列表时，批量标记当前类型的未读通知为已读
      const typeUnread = allNotifs.filter(
        (n) => n.type === idParam.value && !n.isRead,
      );
      for (const n of typeUnread) {
        try {
          await messageApi.markNotificationAsRead(n.notificationId);
        } catch {
          // 单个标记失败不影响后续
        }
      }
    } else {
      const found = allNotifs.find(
        (n) => String(n.notificationId) === String(idParam.value),
      );
      if (found) {
        notification.value = found;
        if (!found.isRead) {
          await messageApi.markNotificationAsRead(idParam.value);
        }
      } else {
        notification.value = null;
      }
    }
  } catch (err) {
    error.value = err.message || "加载通知失败";
  } finally {
    loading.value = false;
  }
}

function navigateToDetail() {
  const link = getDetailLink();
  if (link) {
    router.push(link);
  }
}

function goBack() {
  router.push("/messages");
}

function selectNotification(notif) {
  notification.value = notif;
  if (!notif.isRead) {
    messageApi.markNotificationAsRead(notif.notificationId);
  }
  if (notificationsListRef.value) {
    setTimeout(() => {
      const selectedItem =
        notificationsListRef.value?.querySelector("[data-selected]");
      if (selectedItem) {
        selectedItem.scrollIntoView({ behavior: "smooth", block: "nearest" });
      }
    }, 0);
  }
}

// ===== 生命周期 =====
onMounted(() => {
  fetchNotification();
});
</script>

<template>
  <div class="notification-detail-container">
    <PageLayout to="/messages">
    <PageHeader
      title="通知详情"
      :showSearch="false"
    />

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <p>加载中...</p>
    </div>

    <!-- 错误状态 -->
    <div v-else-if="error" class="error-state">
      <p>{{ error }}</p>
    </div>

    <!-- 未登录状态 -->
    <div v-else-if="!isLoggedIn" class="not-logged-in">
      <p>请先登录</p>
    </div>

    <!-- 信用通知（居中展示） -->
    <div
      v-else-if="notification && isCreditSystemNotification()"
      class="notification-content"
    >
      <div class="system-notification">
        <div class="system-icon">
          <component :is="getTypeIcon(notification.type)" size="80" fill="#667eea" />
        </div>
        <h2 class="system-title">{{ notification.title }}</h2>
        <p class="system-content">{{ notification.content }}</p>
        <p class="system-time">
          {{ new Date(notification.createdDate).toLocaleString("zh-CN") }}
        </p>

        <div class="action-buttons">
          <button
            v-if="getDetailLink()"
            @click="navigateToDetail()"
            class="btn-detail"
          >
            {{ getActionButtonText() }}
          </button>
        </div>
      </div>
    </div>

    <!-- 普通通知 -->
    <div v-else-if="notification" class="notification-content">
      <div class="normal-notification">
        <div class="notification-header">
          <span class="notification-icon">
          <component :is="getTypeIcon(notification.type)" size="40" fill="#667eea" />
        </span>
          <div class="notification-title-group">
            <h2 class="notification-title">{{ notification.title }}</h2>
            <span class="notification-type">{{
              getTypeLabel(notification.type)
            }}</span>
          </div>
        </div>

        <div class="notification-body">
          <p class="notification-text">{{ notification.content }}</p>

          <div v-if="notification.relatedId" class="related-info">
            <span class="label">关联编号：</span>
            <span class="value">{{ notification.relatedId }}</span>
          </div>

          <p class="notification-time">
            {{ new Date(notification.createdDate).toLocaleString("zh-CN") }}
          </p>
        </div>

        <div class="action-buttons">
          <button
            v-if="getDetailLink()"
            @click="navigateToDetail()"
            class="btn-detail"
          >
            {{ getActionButtonText() }}
          </button>
        </div>

        <!-- 同类通知历史 -->
        <div v-if="filteredNotifications.length > 1" class="notification-history">
          <h3 class="history-title">
            {{ getTypeLabel(notification.type) }}历史
          </h3>
          <div ref="notificationsListRef" class="history-list">
            <div
              v-for="notif in filteredNotifications"
              :key="notif.notificationId"
              class="history-item"
              :class="{
                'is-selected':
                  notif.notificationId === notification.notificationId,
              }"
              :data-selected="
                notif.notificationId === notification.notificationId
              "
              @click="selectNotification(notif)"
            >
              <div class="history-item-header">
                <span class="history-item-title">{{ notif.title }}</span>
                <span v-if="!notif.isRead" class="unread-badge">未读</span>
              </div>
              <div class="history-item-time">
                {{ new Date(notif.createdDate).toLocaleString("zh-CN") }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 类型列表视图 -->
    <div v-else-if="isTypeView" class="notification-content">
      <div class="normal-notification">
        <div class="notification-header">
          <span class="notification-icon"><component :is="getTypeIcon(idParam)" size="40" fill="#667eea" /></span>
          <div class="notification-title-group">
            <h2 class="notification-title">{{ getTypeLabel(idParam) }}</h2>
          </div>
        </div>
        <div v-if="filteredNotifications.length > 0" class="type-list">
          <div
            v-for="notif in filteredNotifications"
            :key="notif.notificationId"
            class="type-item"
            :class="{ 'is-unread': !notif.isRead }"
          >
            <div class="type-item-header">
              <span class="type-item-title">{{ notif.title }}</span>
              <span class="type-item-time">{{ new Date(notif.createdDate).toLocaleString("zh-CN") }}</span>
            </div>
            <p class="type-item-content">{{ notif.content }}</p>
          </div>
        </div>
        <p v-else class="empty-tip">暂无相关通知</p>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-else class="empty-state">
      <p>暂无相关通知</p>
      <button @click="goBack" class="btn-back">返回</button>
    </div>
    </PageLayout>
  </div>
</template>

<style scoped>
.notification-detail-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  font-family:
    -apple-system, BlinkMacSystemFont, "Segoe UI", "Microsoft YaHei", sans-serif;
}

:deep(.page-header) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.loading-state,
.error-state,
.not-logged-in,
.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 20px;
  color: #666;
  padding: 40px 20px;
}

.error-state p,
.empty-state p {
  color: #e74c3c;
  font-size: 16px;
}

/* ===== 信用通知居中样式 ===== */
.system-notification {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  gap: 20px;
  text-align: center;
}

.system-icon {
  display: flex;
  justify-content: center;
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-10px);
  }
}

.system-title {
  font-size: 28px;
  color: #333;
  margin: 0;
  font-weight: 600;
}

.system-content {
  font-size: 16px;
  color: #666;
  max-width: 600px;
  line-height: 1.6;
  margin: 20px 0 0 0;
}

.system-time {
  font-size: 13px;
  color: #999;
  margin-top: 30px;
}

/* ===== 普通通知样式 ===== */
.notification-content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}

.normal-notification {
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  padding: 24px;
  margin-bottom: 20px;
}

.notification-header {
  display: flex;
  gap: 16px;
  margin-bottom: 20px;
  align-items: flex-start;
}

.notification-icon {
  flex-shrink: 0;
  display: flex;
  align-items: center;
}

.notification-title-group {
  flex: 1;
}

.notification-title {
  font-size: 20px;
  color: #333;
  margin: 0 0 8px 0;
  font-weight: 600;
}

.notification-type {
  display: inline-block;
  font-size: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
}

.notification-body {
  margin: 20px 0;
}

.notification-text {
  font-size: 15px;
  color: #666;
  line-height: 1.6;
  margin: 0 0 16px 0;
}

.related-info {
  display: flex;
  gap: 12px;
  padding: 10px;
  background: #f9f9f9;
  border-radius: 8px;
  margin-bottom: 12px;
  font-size: 14px;
}

.related-info .label {
  font-weight: 500;
  color: #666;
  min-width: 80px;
}

.related-info .value {
  color: #333;
  flex: 1;
  word-break: break-all;
}

.notification-time {
  font-size: 12px;
  color: #999;
  margin: 20px 0 0 0;
}

/* ===== 按钮样式 ===== */
.action-buttons {
  display: flex;
  gap: 12px;
  margin-top: 30px;
  justify-content: center;
}

.btn-detail,
.btn-back {
  padding: 12px 32px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.2s;
}

.btn-detail {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.btn-detail:hover {
  opacity: 0.9;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.btn-back {
  background: #f0f0f0;
  color: #666;
}

.btn-back:hover {
  background: #e0e0e0;
}

/* ===== 历史通知列表 ===== */
.notification-history {
  margin-top: 30px;
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.history-title {
  padding: 16px 20px;
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #666;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;
}

.history-list {
  max-height: 300px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.history-item {
  padding: 12px 20px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background-color 0.2s;
}

.history-item:last-child {
  border-bottom: none;
}

.history-item:hover {
  background: #f9f9f9;
}

.history-item.is-selected {
  background: linear-gradient(
    90deg,
    rgba(102, 126, 234, 0.1) 0%,
    rgba(118, 75, 162, 0.05) 100%
  );
  border-left: 3px solid #667eea;
  padding-left: 17px;
}

.history-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 4px;
}

.history-item-title {
  font-size: 13px;
  color: #333;
  font-weight: 500;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread-badge {
  display: inline-block;
  padding: 2px 8px;
  background: #667eea;
  color: white;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  flex-shrink: 0;
}

.history-item-time {
  font-size: 12px;
  color: #999;
}

/* 自定义滚动条 */
.history-list::-webkit-scrollbar {
  width: 6px;
}

.history-list::-webkit-scrollbar-track {
  background: transparent;
}

.history-list::-webkit-scrollbar-thumb {
  background: rgba(102, 126, 234, 0.3);
  border-radius: 3px;
}

.history-list::-webkit-scrollbar-thumb:hover {
  background: rgba(102, 126, 234, 0.5);
}

/* 类型列表 */
.type-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.type-item {
  padding: 16px;
  background: var(--bg-soft);
  border-radius: 10px;
}

.type-item.is-unread {
  border-left: 3px solid var(--color-primary);
}

.type-item-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 6px;
}

.type-item-title {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--color-heading);
}

.type-item-time {
  font-size: 0.8rem;
  color: var(--color-text-soft);
  flex-shrink: 0;
}

.type-item-content {
  margin: 0;
  font-size: 0.9rem;
  color: var(--color-text);
  line-height: 1.5;
}

.empty-tip {
  text-align: center;
  color: var(--color-text-soft);
  padding: 24px 0;
  margin: 0;
}

@media (max-width: 768px) {
  .normal-notification {
    padding: 16px;
  }

  .notification-header {
    gap: 12px;
  }

  .notification-icon {
    font-size: 32px;
  }

  .notification-title {
    font-size: 18px;
  }

  .system-icon {
    font-size: 60px;
  }

  .system-title {
    font-size: 22px;
  }

  .action-buttons {
    flex-direction: column;
  }

  .btn-detail,
  .btn-back {
    width: 100%;
  }

  .history-list {
    max-height: 250px;
  }

  .history-item-title {
    font-size: 12px;
  }

  .history-title {
    padding: 12px 16px;
    font-size: 13px;
  }
}
</style>
