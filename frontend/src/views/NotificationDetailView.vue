<script setup>
import { ref, computed, onMounted } from "vue";
import { useRouter, useRoute } from "vue-router";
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
const notificationId = computed(() => route.params.id);

// 同类型的所有通知（按时间倒序排列）
const notificationsOfType = computed(() => {
  if (!notification.value || !allNotifications.value.length) return [];

  return allNotifications.value
    .filter(
      (n) =>
        getNotificationCategory(n.type) ===
        getNotificationCategory(notification.value.type),
    )
    .sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));
});

// 通知分类
function getNotificationCategory(type) {
  if (type === "order_requested" || type === "order_accepted")
    return "order_request";
  if (type.startsWith("order_")) return "order_status";
  if (type === "credit_changed") return "credit";
  if (type === "comment_reply" || type === "like_notification")
    return "interaction";
  return "other";
}

function getCategoryLabel(category) {
  const labels = {
    order_request: "接单请求",
    order_status: "订单状态",
    credit: "信用变更",
    interaction: "互动通知",
  };
  return labels[category] || "系统通知";
}

// 根据通知类型获取 icon
function getNotificationIcon(type) {
  const icons = {
    order_requested: "📦",
    order_accepted: "✅",
    order_created: "📦",
    order_rejected: "❌",
    order_completed: "✅",
    order_cancelled: "🚫",
    order_disputed: "⚠️",
    order_reviewed: "⭐",
    order_status_changed: "📋",
    credit_changed: "💰",
    comment_reply: "💬",
    like_notification: "❤️",
  };
  return icons[type] || "📬";
}

// 根据通知类型获取色彩标签
function getTypeLabel(type) {
  const labels = {
    order_requested: "接单请求",
    order_accepted: "接单接受",
    order_created: "订单创建",
    order_rejected: "接单拒绝",
    order_completed: "订单完成",
    order_cancelled: "订单取消",
    order_disputed: "订单投诉",
    order_reviewed: "收到评价",
    order_status_changed: "订单更新",
    credit_changed: "信用变更",
    comment_reply: "评论回复",
    like_notification: "获赞通知",
  };
  return labels[type] || "系统通知";
}

// 获取详情页链接
function getDetailLink() {
  if (!notification.value) return null;

  const { type, orderId, contentId } = notification.value;

  // 订单相关通知
  if (type.startsWith("order_") && orderId) {
    return `/orders/${orderId}`;
  }

  // 接单拒绝、接单请求相关，跳转需求
  if ((type === "order_requested" || type === "order_rejected") && contentId) {
    return `/demand/${contentId}`;
  }

  // 信用通知
  if (type === "credit_changed") {
    return "/credit";
  }

  // 其他互动通知，跳转相关内容
  if (contentId) {
    // 判断是需求还是咨询
    if (contentId.startsWith("d-")) {
      return `/demand/${contentId}`;
    } else if (contentId.startsWith("i-")) {
      return `/information/${contentId}`;
    }
  }

  return null;
}

// 是否是系统通知（没有关联内容的纯信用通知）
function isSystemNotification() {
  return (
    notification.value &&
    notification.value.type === "credit_changed" &&
    !notification.value.contentId
  );
}

// 获取详情按钮文本
function getActionButtonText() {
  if (!notification.value) return "查看详情";

  const { type, orderId } = notification.value;

  if (orderId) return "查看订单";
  if (type === "credit_changed") return "查看信用";
  if (type.startsWith("order_")) return "查看需求";

  return "查看详情";
}

// ===== 方法 =====
async function fetchNotification() {
  if (!isLoggedIn.value || !notificationId.value) return;

  try {
    loading.value = true;
    const response = await messageApi.getNotifications();
    const allNotifs = response.data || [];
    allNotifications.value = allNotifs;

    const found = allNotifs.find(
      (n) => n.notificationId === notificationId.value,
    );

    if (found) {
      notification.value = found;
      // 标记为已读
      if (!found.isRead) {
        await messageApi.markNotificationAsRead(notificationId.value);
      }
    } else {
      error.value = "通知不存在";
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
  // 标记为已读
  if (!notif.isRead) {
    messageApi.markNotificationAsRead(notif.notificationId);
  }
  // 滚动列表使该通知可见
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
    <!-- 顶部导航 -->
    <PageHeader
      title="通知详情"
      :showSearch="false"
      :showBackButton="true"
      @back="goBack"
    />

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <p>加载中...</p>
    </div>

    <!-- 错误状态 -->
    <div v-else-if="error" class="error-state">
      <p>{{ error }}</p>
      <button @click="goBack" class="btn-back">返回</button>
    </div>

    <!-- 未登录状态 -->
    <div v-else-if="!isLoggedIn" class="not-logged-in">
      <p>请先登录</p>
    </div>

    <!-- 通知详情内容 -->
    <div v-else-if="notification" class="notification-content">
      <!-- 系统通知（居中） -->
      <div v-if="isSystemNotification()" class="system-notification">
        <div class="system-icon">
          {{ getNotificationIcon(notification.type) }}
        </div>
        <h2 class="system-title">{{ notification.title }}</h2>
        <p class="system-content">{{ notification.content }}</p>
        <p class="system-time">
          {{ new Date(notification.createdDate).toLocaleString("zh-CN") }}
        </p>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <button @click="navigateToDetail()" class="btn-detail">
            {{ getActionButtonText() }}
          </button>
          <button @click="goBack" class="btn-back">返回</button>
        </div>
      </div>

      <!-- 普通通知（左对齐） -->
      <div v-else class="normal-notification">
        <div class="notification-header">
          <span class="notification-icon">{{
            getNotificationIcon(notification.type)
          }}</span>
          <div class="notification-title-group">
            <h2 class="notification-title">{{ notification.title }}</h2>
            <span class="notification-type">{{
              getTypeLabel(notification.type)
            }}</span>
          </div>
        </div>

        <div class="notification-body">
          <p class="notification-text">{{ notification.content }}</p>

          <!-- 关联信息 -->
          <div v-if="notification.relatedUserName" class="related-info">
            <span class="label">相关用户：</span>
            <span class="value">{{ notification.relatedUserName }}</span>
          </div>

          <div v-if="notification.orderId" class="related-info">
            <span class="label">订单号：</span>
            <span class="value">{{ notification.orderId }}</span>
          </div>

          <p class="notification-time">
            {{ new Date(notification.createdDate).toLocaleString("zh-CN") }}
          </p>
        </div>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <button @click="navigateToDetail()" class="btn-detail">
            {{ getActionButtonText() }}
          </button>
          <button @click="goBack" class="btn-back">返回</button>
        </div>

        <!-- 历史通知列表 -->
        <div v-if="notificationsOfType.length > 1" class="notification-history">
          <h3 class="history-title">
            {{
              getCategoryLabel(getNotificationCategory(notification.type))
            }}历史
          </h3>
          <div ref="notificationsListRef" class="history-list">
            <div
              v-for="notif in notificationsOfType"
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

    <!-- 空状态 -->
    <div v-else class="empty-state">
      <p>通知不存在</p>
      <button @click="goBack" class="btn-back">返回</button>
    </div>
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

/* ===== 顶部导航 ===== */
:deep(.page-header) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

/* ===== 内容区 ===== */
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

/* ===== 系统通知样式 ===== */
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
  font-size: 80px;
  animation: bounce 1s infinite;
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
  font-size: 40px;
  flex-shrink: 0;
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

/* ===== 历史通知列表样式 ===== */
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

/* ===== 响应式设计 ===== */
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
