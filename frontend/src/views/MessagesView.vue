<!--
  MessagesView - 消息中心页面
  功能说明：
  - 显示私聊列表（按最后消息时间排序）
  - 支持按昵称搜索对话
  - 显示未读消息数
  - 点击进入一对一聊天
-->

<script setup>
import { onMounted, ref, computed } from "vue";
import { useRouter } from "vue-router";
import PageHeader from "../components/PageHeader.vue";
import SearchInput from "../components/SearchInput.vue";
import {
  getConversations,
  getUnreadMessageCount,
  getNotifications,
  getUnreadNotificationCount,
} from "@/services/messageApi";
import { useAuth } from "@/composables/useAuth";

const router = useRouter();
const { isLoggedIn } = useAuth();

// ===== 页面数据状态 =====
const loading = ref(true);
const error = ref(null);
const notLoggedIn = ref(false);
const searchKeyword = ref("");
const conversations = ref([]);
const notifications = ref([]);
const totalUnreadCount = ref(0);
const unreadNotificationCount = ref(0);

// ===== 计算属性 =====
const filteredConversations = computed(() => {
  if (!searchKeyword.value.trim()) {
    return conversations.value;
  }

  const keyword = searchKeyword.value.trim().toLowerCase();
  return conversations.value.filter((conv) =>
    conv.participantName.toLowerCase().includes(keyword),
  );
});

// 通知分类优先级：1-接单请求 2-订单状态 3-互动通知 4-信用分通知
function getCategoryPriority(type) {
  if (type === "order_requested") return 1;
  if (type.startsWith("order_")) return 2;
  if (
    ["interaction_comment", "comment_reply", "like_notification"].includes(type)
  )
    return 3;
  if (type === "credit_changed") return 4;
  return 5;
}

// 合并订单相关通知（同一订单/需求只显示最新的订单状态）
const mergedNotifications = computed(() => {
  const orderNotificationMap = new Map();
  const typeNotificationMap = new Map();

  notifications.value.forEach((notification) => {
    // 订单相关通知按订单ID或需求ID合并
    if (
      [
        "order_requested",
        "order_accepted",
        "order_rejected",
        "order_created",
        "order_completed",
        "order_cancelled",
        "order_status_changed",
        "order_disputed",
        "order_reviewed",
      ].includes(notification.type)
    ) {
      const key = notification.orderId || notification.contentId;
      if (!orderNotificationMap.has(key)) {
        orderNotificationMap.set(key, notification);
      } else {
        const existing = orderNotificationMap.get(key);
        if (
          new Date(notification.createdDate) > new Date(existing.createdDate)
        ) {
          orderNotificationMap.set(key, notification);
        }
      }
    } else {
      // 其他类型通知：每种类型保留最新的一条
      if (!typeNotificationMap.has(notification.type)) {
        typeNotificationMap.set(notification.type, notification);
      } else {
        const existing = typeNotificationMap.get(notification.type);
        if (
          new Date(notification.createdDate) > new Date(existing.createdDate)
        ) {
          typeNotificationMap.set(notification.type, notification);
        }
      }
    }
  });

  const allMerged = [
    ...Array.from(orderNotificationMap.values()),
    ...Array.from(typeNotificationMap.values()),
  ];

  // 按分类优先级排序，同类内按时间倒序
  return allMerged.sort((a, b) => {
    const catDiff = getCategoryPriority(a.type) - getCategoryPriority(b.type);
    if (catDiff !== 0) return catDiff;
    return new Date(b.createdDate) - new Date(a.createdDate);
  });
});

// ===== 数据获取函数 =====
function goLogin() {
  router.push("/auth");
}

async function fetchConversations() {
  loading.value = true;
  error.value = null;

  if (!isLoggedIn.value) {
    notLoggedIn.value = true;
    loading.value = false;
    return;
  }

  try {
    const options = {};
    if (searchKeyword.value.trim()) {
      options.keyword = searchKeyword.value.trim();
    }

    // 获取对话列表
    const response = await getConversations(options);
    conversations.value = response?.data || [];

    // 获取未读消息总数
    try {
      const unreadRes = await getUnreadMessageCount();
      totalUnreadCount.value = unreadRes?.data?.unreadCount || 0;
    } catch (err) {
      console.warn("获取未读消息数失败", err);
    }

    // 获取系统通知
    try {
      const notificationsRes = await getNotifications();
      notifications.value = notificationsRes?.data || [];
    } catch (err) {
      console.warn("获取系统通知失败", err);
    }

    // 获取未读通知数量
    try {
      const unreadNotifRes = await getUnreadNotificationCount();
      unreadNotificationCount.value = unreadNotifRes?.data?.unreadCount || 0;
    } catch (err) {
      console.warn("获取未读通知数失败", err);
    }
  } catch (err) {
    error.value = "无法加载消息列表，请稍后再试。";
    console.error(err);
  } finally {
    loading.value = false;
  }
}

function reload() {
  fetchConversations();
}

function handleSearch(keyword) {
  searchKeyword.value = keyword;
  fetchConversations();
}

function goToChat(conversation) {
  router.push({
    name: "chat-detail",
    params: { participantId: conversation.participantId },
  });
}

function formatTime(dateStr) {
  const date = new Date(dateStr);
  const now = new Date();

  // 计算时间差
  const diffMs = now - date;
  const diffMins = Math.floor(diffMs / (1000 * 60));
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60));
  const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));

  if (diffMins < 1) return "刚刚";
  if (diffMins < 60) return `${diffMins}分钟前`;
  if (diffHours < 24) return `${diffHours}小时前`;
  if (diffDays < 7) return `${diffDays}天前`;

  // 显示日期
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${month}-${day}`;
}

function truncateMessage(msg, maxLength = 30) {
  if (!msg) return "(无消息)";
  if (msg.length > maxLength) {
    return msg.substring(0, maxLength) + "...";
  }
  return msg;
}

function getNotificationIcon(type) {
  const iconMap = {
    // 订单相关通知（全部用📦表示）
    order_requested: "📦", // 收到接单请求
    order_accepted: "📦", // 接单请求已接受
    order_rejected: "📦", // 接单请求已拒绝
    order_created: "📦", // 订单已创建
    order_completed: "📦", // 订单已完成
    order_cancelled: "📦", // 订单已取消
    order_disputed: "⚖️", // 订单已投诉
    order_reviewed: "⭐", // 已收到评价
    order_status_changed: "📦", // 订单状态变更
    // 其他通知
    credit_changed: "💰",
    interaction_comment: "💬",
  };
  return iconMap[type] || "📬";
}

function handleNotificationClick(notification) {
  // 导航到通知详情页面
  router.push({
    name: "notification-detail",
    params: { id: notification.notificationId },
  });
}

// ===== 生命周期钩子 =====
onMounted(() => {
  fetchConversations();
});
</script>

<template>
  <main class="design-page">
    <section class="design-shell">
      <!-- 加载状态 -->
      <section v-if="loading" class="glass-card loading-state">
        <div class="loading-spinner">加载中...</div>
      </section>

      <!-- 未登录状态 -->
      <section v-else-if="notLoggedIn" class="glass-card error-state">
        <div class="error-message">
          <h2>请先登录</h2>
          <p>访问消息需要登录，请登录后重试。</p>
          <button class="primary-button" @click="goLogin">前往登录</button>
        </div>
      </section>

      <!-- 错误状态 -->
      <section v-else-if="error" class="glass-card error-state">
        <div class="error-message">
          <h2>加载失败</h2>
          <p>{{ error }}</p>
          <button class="secondary-button" @click="reload">重新加载</button>
        </div>
      </section>

      <!-- 正常内容 -->
      <template v-else>
        <PageHeader :title="'消息中心'" :show-search="false" />

        <!-- 系统通知部分 -->
        <section
          class="glass-card notifications-section"
          v-if="mergedNotifications.length > 0"
        >
          <div class="notifications-header">
            <h3>系统通知</h3>
            <span v-if="unreadNotificationCount > 0" class="notification-badge"
              >{{ unreadNotificationCount }}条未读</span
            >
          </div>
          <div class="notifications-list">
            <div
              v-for="notification in mergedNotifications"
              :key="notification.notificationId"
              class="notification-item"
              :class="{ 'is-unread': !notification.isRead }"
              @click="handleNotificationClick(notification)"
            >
              <div class="notification-icon">
                {{ getNotificationIcon(notification.type) }}
              </div>
              <div class="notification-content">
                <div class="notification-title">{{ notification.title }}</div>
                <div class="notification-text">
                  {{ truncateMessage(notification.content, 35) }}
                </div>
                <div class="notification-time">
                  {{ formatTime(notification.createdDate) }}
                </div>
              </div>
              <div v-if="!notification.isRead" class="unread-dot"></div>
            </div>
          </div>
        </section>

        <!-- 搜索栏 -->
        <section class="glass-card search-section">
          <SearchInput
            v-model="searchKeyword"
            placeholder="搜索昵称..."
            @search="handleSearch"
          />
          <div v-if="totalUnreadCount > 0" class="unread-badge">
            {{ totalUnreadCount }}条未读
          </div>
        </section>

        <!-- 对话列表 -->
        <section class="glass-card conversations-section">
          <div
            v-if="filteredConversations.length > 0"
            class="conversations-list"
          >
            <div
              v-for="conversation in filteredConversations"
              :key="conversation.conversationId"
              class="conversation-item"
              @click="goToChat(conversation)"
            >
              <!-- 头像 -->
              <div class="avatar">
                {{ (conversation.participantName || "?").slice(0, 1) }}
              </div>

              <!-- 对话内容 -->
              <div class="conversation-content">
                <div class="conversation-header">
                  <h3 class="participant-name">
                    {{ conversation.participantName }}
                  </h3>
                  <span class="last-message-time">{{
                    formatTime(conversation.lastMessageTime)
                  }}</span>
                </div>
                <p class="last-message">
                  {{ truncateMessage(conversation.lastMessage) }}
                </p>
              </div>

              <!-- 未读数 -->
              <div v-if="conversation.unreadCount > 0" class="unread-count">
                {{
                  conversation.unreadCount > 99
                    ? "99+"
                    : conversation.unreadCount
                }}
              </div>
            </div>
          </div>

          <p v-else class="empty-tip">
            {{ searchKeyword.trim() ? "未找到相关对话" : "还没有消息" }}
          </p>
        </section>
      </template>
    </section>
  </main>
</template>

<style scoped>
.search-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.search-section > :first-child {
  flex: 1;
}

.unread-badge {
  padding: 6px 12px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border-radius: 999px;
  font-size: 0.85rem;
  font-weight: 600;
  white-space: nowrap;
}

.notifications-section {
  padding: 0;
  border-radius: 14px;
  overflow: hidden;
  margin-bottom: 16px;
}

.notifications-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid var(--line-soft);
  background: var(--bg-soft);
}

.notifications-header h3 {
  margin: 0;
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--color-heading);
}

.notification-badge {
  padding: 2px 8px;
  background: var(--color-primary-hover);
  color: white;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
}

.notifications-list {
  display: flex;
  flex-direction: column;
}

.notification-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--line-soft);
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.notification-item:last-child {
  border-bottom: none;
}

.notification-item:hover {
  background: var(--bg-soft);
}

.notification-item.is-unread {
  background: rgba(102, 126, 234, 0.03);
}

.notification-icon {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  background: rgba(102, 126, 234, 0.1);
}

.notification-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.notification-title {
  margin: 0;
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-heading);
}

.notification-text {
  margin: 0;
  font-size: 0.85rem;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.notification-time {
  margin: 0;
  font-size: 0.8rem;
  color: var(--color-text-secondary);
}

.unread-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary-hover);
}

.conversations-section {
  padding: 0;
  border-radius: 14px;
  overflow: hidden;
}

.conversations-list {
  display: flex;
  flex-direction: column;
}

.conversation-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--line-soft);
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.conversation-item:last-child {
  border-bottom: none;
}

.conversation-item:hover {
  background: var(--bg-soft);
}

.avatar {
  flex-shrink: 0;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 1.1rem;
}

.conversation-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0; /* 确保文本省略号正常工作 */
}

.conversation-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.participant-name {
  margin: 0;
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--color-heading);
}

.last-message-time {
  flex-shrink: 0;
  font-size: 0.85rem;
  color: var(--color-text-secondary);
}

.last-message {
  margin: 0;
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.unread-count {
  flex-shrink: 0;
  min-width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--color-primary-hover);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8rem;
  font-weight: 700;
}

.empty-tip {
  padding: 40px 16px;
  text-align: center;
  color: var(--color-text-secondary);
  margin: 0;
}

.loading-state,
.error-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 300px;
}

.loading-spinner {
  color: var(--color-text-secondary);
  font-size: 1rem;
}

.error-message {
  text-align: center;
}

.error-message h2 {
  margin: 0 0 8px;
  font-size: 1.3rem;
  color: var(--color-heading);
}

.error-message p {
  margin: 0 0 16px;
  color: var(--color-text-secondary);
  font-size: 0.95rem;
}
</style>
