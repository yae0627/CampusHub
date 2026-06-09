<script setup>
import { onMounted, ref, computed } from "vue";
import { useRouter } from "vue-router";
import PageHeader from "../components/PageHeader.vue";
import SearchInput from "../components/SearchInput.vue";
import { TransactionOrder, Level, BalanceTwo, Config } from "@icon-park/vue-next";
import {
  getConversations,
  getUnreadMessageCount,
  getNotifications,
  getUnreadNotificationCount,
} from "@/services/messageApi";
import BackFloating from "../components/BackFloating.vue";
import { searchUsers } from "@/services/userApi";
import { useAuth } from "@/composables/useAuth";

const router = useRouter();
const { isLoggedIn } = useAuth();

const loading = ref(true);
const error = ref(null);
const notLoggedIn = ref(false);
const searchKeyword = ref("");
const isSearching = ref(false);
const searchResults = ref([]);

const conversations = ref([]);
const totalUnreadCount = ref(0);

const notifications = ref([]);
const unreadNotificationCount = ref(0);
const activeNotifTab = ref("ORDER_NOTIFICATION");

const notifTabs = [
  { key: "ORDER_NOTIFICATION", label: "订单通知", icon: TransactionOrder },
  { key: "CREDIT_NOTIFICATION", label: "信用通知", icon: Level },
  { key: "CONFLICT_NOTIFICATION", label: "冲突通知", icon: BalanceTwo },
  { key: "SYSTEM_NOTIFICATION", label: "系统通知", icon: Config },
];

const filteredConversations = computed(() => {
  if (!searchKeyword.value.trim()) return conversations.value;
  const keyword = searchKeyword.value.trim().toLowerCase();
  return conversations.value.filter((conv) =>
    conv.participantName.toLowerCase().includes(keyword),
  );
});

function latestNotif(type) {
  const list = notifications.value
    .filter((n) => n.type === type)
    .sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));
  return list[0] || null;
}

function unreadCountByType(type) {
  return notifications.value.filter((n) => n.type === type && !n.isRead).length;
}

function goToNotifDetail(type) {
  router.push({ name: "notification-detail", params: { id: type } });
}

function goToChat(conversation) {
  router.push({
    name: "chat-detail",
    params: { participantId: conversation.participantId },
  });
}

function contactUser(user) {
  router.push({ name: "chat-detail", params: { participantId: user.userId } });
}

function formatTime(dateStr) {
  const date = new Date(dateStr);
  const now = new Date();
  const diffMs = now - date;
  const diffMins = Math.floor(diffMs / 60000);
  const diffHours = Math.floor(diffMs / 3600000);
  const diffDays = Math.floor(diffMs / 86400000);
  if (diffMins < 1) return "刚刚";
  if (diffMins < 60) return `${diffMins}分钟前`;
  if (diffHours < 24) return `${diffHours}小时前`;
  if (diffDays < 7) return `${diffDays}天前`;
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${month}-${day}`;
}

function truncate(msg, maxLength = 30) {
  if (!msg) return "(无消息)";
  if (msg.length > maxLength) return msg.substring(0, maxLength) + "...";
  return msg;
}

async function handleSearch(keyword) {
  searchKeyword.value = keyword;
  const kw = keyword.trim();
  if (kw) {
    isSearching.value = true;
    try {
      const res = await searchUsers(kw);
      searchResults.value = res?.data || [];
    } catch {
      searchResults.value = [];
    }
  } else {
    isSearching.value = false;
    searchResults.value = [];
  }
}

async function fetchData() {
  loading.value = true;
  error.value = null;
  if (!isLoggedIn.value) {
    notLoggedIn.value = true;
    loading.value = false;
    return;
  }
  try {
    const convRes = await getConversations();
    conversations.value = convRes?.data || [];
    try {
      const unreadRes = await getUnreadMessageCount();
      totalUnreadCount.value = unreadRes?.data?.unreadCount || 0;
    } catch {}
    try {
      const notifRes = await getNotifications();
      notifications.value = notifRes?.data || [];
    } catch {}
    try {
      const unreadNotifRes = await getUnreadNotificationCount();
      unreadNotificationCount.value = unreadNotifRes?.data?.unreadCount || 0;
    } catch {}
  } catch (err) {
    error.value = "无法加载消息列表，请稍后再试。";
  } finally {
    loading.value = false;
  }
}

function goLogin() {
  router.push("/auth");
}

onMounted(() => fetchData());
</script>

<template>
  <main class="design-page">
    <BackFloating to="/home" />
    <section class="design-shell">
      <section v-if="loading" class="glass-card loading-state">
        <p>加载中...</p>
      </section>

      <section v-else-if="notLoggedIn" class="glass-card error-state">
        <h2>请先登录</h2>
        <p>访问消息需要登录，请登录后重试。</p>
        <button class="primary-button" @click="goLogin">前往登录</button>
      </section>

      <section v-else-if="error" class="glass-card error-state">
        <h2>加载失败</h2>
        <p>{{ error }}</p>
        <button class="secondary-button" @click="fetchData">重新加载</button>
      </section>

      <template v-else>
        <PageHeader :title="'消息中心'" :show-search="false" />

        <!-- 搜索框 -->
        <section class="glass-card search-section">
          <SearchInput
            v-model="searchKeyword"
            placeholder="输入昵称或学号搜索用户..."
            @search="handleSearch"
          />
        </section>

        <!-- 搜索结果：两栏布局 -->
        <template v-if="isSearching">
          <div class="search-two-col">
            <!-- 左栏：用户 -->
            <section class="glass-card search-col">
              <h3 class="col-title">用户</h3>
              <div v-if="searchResults.length > 0" class="user-result-list">
                <div
                  v-for="user in searchResults"
                  :key="user.userId"
                  class="user-result-item"
                >
                  <div class="user-result-avatar">
                    {{ user.nickname?.slice(0, 1) || "?" }}
                  </div>
                  <div class="user-result-info">
                    <span class="user-result-name">{{ user.nickname }}</span>
                    <span class="user-result-campus">{{ user.campus }}</span>
                  </div>
                  <button class="secondary-button contact-btn" @click="contactUser(user)">
                    联系他
                  </button>
                </div>
              </div>
              <p v-else class="empty-tip">暂无匹配用户</p>
            </section>

            <!-- 右栏：聊天记录 -->
            <section class="glass-card search-col">
              <h3 class="col-title">聊天记录</h3>
              <div v-if="filteredConversations.length > 0" class="conv-list">
                <div
                  v-for="conv in filteredConversations"
                  :key="conv.conversationId"
                  class="conversation-item"
                  @click="goToChat(conv)"
                >
                  <div class="avatar">
                    {{ (conv.participantName || "?").slice(0, 1) }}
                  </div>
                  <div class="conversation-content">
                    <div class="conversation-header">
                      <h4 class="participant-name">{{ conv.participantName }}</h4>
                      <span class="last-message-time">{{ formatTime(conv.lastMessageTime) }}</span>
                    </div>
                    <p class="last-message">{{ truncate(conv.lastMessage) }}</p>
                  </div>
                  <div v-if="conv.unreadCount > 0" class="unread-count">
                    {{ conv.unreadCount > 99 ? "99+" : conv.unreadCount }}
                  </div>
                </div>
              </div>
              <p v-else class="empty-tip">暂无相关聊天</p>
            </section>
          </div>
        </template>

        <!-- 默认视图：系统通知 + 聊天 -->
        <template v-else>
          <!-- 系统通知 -->
          <section class="glass-card notif-section">
            <h3 class="col-title">系统通知</h3>
            <div class="notif-tabs">
              <button
                v-for="tab in notifTabs"
                :key="tab.key"
                :class="['notif-tab', { 'notif-tab--active': activeNotifTab === tab.key }]"
                @click="activeNotifTab = tab.key"
              >
                <component :is="tab.icon" size="18" fill="currentColor" />
                <span>{{ tab.label }}</span>
                <span v-if="unreadCountByType(tab.key) > 0" class="tab-badge">
                  {{ unreadCountByType(tab.key) }}
                </span>
              </button>
            </div>
            <div
              class="notif-preview"
              @click="goToNotifDetail(activeNotifTab)"
            >
              <template v-if="latestNotif(activeNotifTab)">
                <p class="notif-preview-title">{{ latestNotif(activeNotifTab).title }}</p>
                <p class="notif-preview-content">{{ truncate(latestNotif(activeNotifTab).content, 40) }}</p>
                <div class="notif-preview-footer">
                  <span class="notif-preview-time">{{ formatTime(latestNotif(activeNotifTab).createdDate) }}</span>
                  <span class="notif-preview-hint">点击进入详情页 →</span>
                </div>
              </template>
              <p v-else class="empty-tip">暂无通知</p>
            </div>
          </section>

          <!-- 私聊 -->
          <section class="glass-card conv-section">
            <h3 class="col-title">
              私聊
              <span v-if="totalUnreadCount > 0" class="unread-badge">{{ totalUnreadCount }}条未读</span>
            </h3>
            <div v-if="conversations.length > 0" class="conv-list">
              <div
                v-for="conv in conversations"
                :key="conv.conversationId"
                class="conversation-item"
                @click="goToChat(conv)"
              >
                <div class="avatar">
                  {{ (conv.participantName || "?").slice(0, 1) }}
                </div>
                <div class="conversation-content">
                  <div class="conversation-header">
                    <h4 class="participant-name">{{ conv.participantName }}</h4>
                    <span class="last-message-time">{{ formatTime(conv.lastMessageTime) }}</span>
                  </div>
                  <p class="last-message">{{ truncate(conv.lastMessage) }}</p>
                </div>
                <div v-if="conv.unreadCount > 0" class="unread-count">
                  {{ conv.unreadCount > 99 ? "99+" : conv.unreadCount }}
                </div>
              </div>
            </div>
            <p v-else class="empty-tip">暂无聊天</p>
          </section>
        </template>
      </template>
    </section>
  </main>
</template>

<style scoped>
.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 300px;
  gap: 12px;
}

.error-state h2 {
  margin: 0;
  color: var(--color-heading);
}
.error-state p {
  margin: 0;
  color: var(--color-text);
}

.search-section {
  margin-bottom: 16px;
}

.col-title {
  margin: 0 0 16px;
  font-size: 1rem;
  font-weight: 700;
  color: var(--color-heading);
  display: flex;
  align-items: center;
  gap: 8px;
}

.unread-badge {
  padding: 2px 8px;
  background: var(--color-primary-hover);
  color: white;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
}

/* 系统通知 */
.notif-section {
  margin-bottom: 16px;
}

.notif-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.notif-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border: 1px solid var(--line-default);
  border-radius: 10px;
  background: var(--bg-card);
  color: var(--color-text);
  font-size: 0.85rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.notif-tab:hover {
  border-color: var(--color-primary);
  color: var(--color-primary-hover);
}

.notif-tab--active {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
}

.tab-badge {
  padding: 1px 6px;
  background: var(--error);
  color: white;
  border-radius: 999px;
  font-size: 0.7rem;
  font-weight: 700;
}

.notif-preview {
  padding: 12px 16px;
  background: var(--bg-soft);
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
}

.notif-preview:hover {
  background: var(--bg-mute);
}

.notif-preview-title {
  margin: 0 0 4px;
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-heading);
}

.notif-preview-content {
  margin: 0 0 4px;
  font-size: 0.85rem;
  color: var(--color-text);
}

.notif-preview-time {
  font-size: 0.75rem;
  color: var(--color-text-soft);
}

.notif-preview-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notif-preview-hint {
  font-size: 0.75rem;
  color: var(--color-primary);
  opacity: 0.7;
}

/* 搜索两栏 */
.search-two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.search-col {
  min-height: 200px;
}

/* 用户搜索结果 */
.user-result-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.user-result-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--bg-soft);
  border-radius: 10px;
}

.user-result-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: grid;
  place-items: center;
  font-weight: 700;
  flex-shrink: 0;
}

.user-result-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-result-name {
  font-weight: 600;
  color: var(--color-heading);
}

.user-result-campus {
  font-size: 0.8rem;
  color: var(--color-text);
}

.contact-btn {
  padding: 6px 14px;
  font-size: 0.8rem;
  min-height: 32px;
}

/* 对话列表 */
.conv-section,
.search-col {
  margin-bottom: 16px;
}

.conv-list {
  display: flex;
  flex-direction: column;
}

.conversation-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line-soft);
  cursor: pointer;
  transition: background 0.2s;
}

.conversation-item:last-child {
  border-bottom: none;
}

.conversation-item:hover {
  background: var(--bg-soft);
  margin: 0 -16px;
  padding-left: 16px;
  padding-right: 16px;
  border-radius: 8px;
}

.avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 1rem;
  flex-shrink: 0;
}

.conversation-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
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
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.last-message {
  margin: 0;
  font-size: 0.85rem;
  color: var(--color-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.unread-count {
  flex-shrink: 0;
  min-width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--color-primary-hover);
  color: white;
  display: grid;
  place-items: center;
  font-size: 0.75rem;
  font-weight: 700;
}

.empty-tip {
  padding: 24px 0;
  text-align: center;
  color: var(--color-text-soft);
  font-size: 0.9rem;
  margin: 0;
}

@media (max-width: 768px) {
  .search-two-col {
    grid-template-columns: 1fr;
  }
  .notif-tabs {
    flex-wrap: wrap;
  }
}
</style>
