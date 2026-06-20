<script setup>
import { ref, computed, onMounted, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import { TransactionOrder, Level, BalanceTwo, Config, Down, Right } from "@icon-park/vue-next";
import PageLayout from "../components/PageLayout.vue";
import PageHeader from "../components/PageHeader.vue";
import BackToTop from "../components/BackToTop.vue";
import { useAuth } from "../composables/useAuth";
import messageApi from "../services/messageApi";
import { getOrderDetail } from "../services/orderApi";
import { disputeApi } from "../services/disputeApi";

const router = useRouter();
const route = useRoute();
const { isLoggedIn } = useAuth();

const notification = ref(null);
const allNotifications = ref([]);
const loading = ref(false);
const error = ref(null);
const notificationsListRef = ref(null);

// 分组数据
const orderGroups = ref([]);
const conflictGroups = ref([]);
// 展开的分组 ID 集合
const expandedGroups = ref(new Set());

const NOTIF_TYPES = ["ORDER_NOTIFICATION", "CREDIT_NOTIFICATION", "CONFLICT_NOTIFICATION", "SYSTEM_NOTIFICATION"];
const idParam = computed(() => route.params.id);
const isTypeView = computed(() => NOTIF_TYPES.includes(idParam.value));
const isOrderTypeView = computed(() => isTypeView.value && idParam.value === "ORDER_NOTIFICATION");
const isConflictTypeView = computed(() => isTypeView.value && idParam.value === "CONFLICT_NOTIFICATION");
const isGroupedTypeView = computed(() => isOrderTypeView.value || isConflictTypeView.value);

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

function isCreditSystemNotification() {
  if (!notification.value) return false;
  return notification.value.type === "CREDIT_NOTIFICATION";
}

function getDetailLink() {
  if (!notification.value) return null;
  const { type, relatedId } = notification.value;
  if (type === "ORDER_NOTIFICATION" && relatedId) return `/orders/${relatedId}`;
  if (type === "CREDIT_NOTIFICATION") return "/credit";
  if (type === "CONFLICT_NOTIFICATION" && relatedId) return `/disputes/${relatedId}`;
  return null;
}

function getActionButtonText() {
  if (!notification.value) return "查看详情";
  if (notification.value.type === "ORDER_NOTIFICATION") return "查看订单";
  if (notification.value.type === "CREDIT_NOTIFICATION") return "查看信用";
  if (notification.value.type === "CONFLICT_NOTIFICATION") return "查看纠纷";
  return "查看详情";
}

async function buildOrderGroups(orderNotifs) {
  const orderIdSet = new Set();
  orderNotifs.forEach((n) => {
    if (n.relatedId) orderIdSet.add(n.relatedId);
  });

  const orderDetailMap = {};
  await Promise.all(
    [...orderIdSet].map(async (orderId) => {
      try {
        const res = await getOrderDetail(orderId);
        orderDetailMap[orderId] = res?.data?.demandTitle || "";
      } catch {
        orderDetailMap[orderId] = "";
      }
    }),
  );

  const grouped = {};
  orderNotifs.forEach((n) => {
    const oid = n.relatedId || "0";
    if (!grouped[oid]) grouped[oid] = [];
    grouped[oid].push(n);
  });

  orderGroups.value = Object.entries(grouped)
    .map(([orderId, notifs]) => {
      const sorted = notifs.sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));
      return {
        orderId: orderId === "0" ? null : orderId,
        demandTitle: orderDetailMap[orderId] || "",
        latestNotif: sorted[0],
        notifications: sorted,
      };
    })
    .sort((a, b) => new Date(b.latestNotif.createdDate) - new Date(a.latestNotif.createdDate));
}

async function buildConflictGroups(conflictNotifs) {
  const disputeIdSet = new Set();
  conflictNotifs.forEach((n) => {
    if (n.relatedId) disputeIdSet.add(n.relatedId);
  });

  const disputeDetailMap = {};
  await Promise.all(
    [...disputeIdSet].map(async (disputeId) => {
      try {
        const res = await disputeApi.getDisputeDetail(disputeId);
        const d = res?.data || res;
        disputeDetailMap[disputeId] = d.reason || "";
      } catch {
        disputeDetailMap[disputeId] = "";
      }
    }),
  );

  const grouped = {};
  conflictNotifs.forEach((n) => {
    const did = n.relatedId || "0";
    if (!grouped[did]) grouped[did] = [];
    grouped[did].push(n);
  });

  conflictGroups.value = Object.entries(grouped)
    .map(([disputeId, notifs]) => {
      const sorted = notifs.sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));
      return {
        disputeId: disputeId === "0" ? null : disputeId,
        reason: disputeDetailMap[disputeId] || "",
        latestNotif: sorted[0],
        notifications: sorted,
      };
    })
    .sort((a, b) => new Date(b.latestNotif.createdDate) - new Date(a.latestNotif.createdDate));
}

function toggleExpand(id) {
  const key = String(id);
  const next = new Set(expandedGroups.value);
  if (next.has(key)) {
    next.delete(key);
  } else {
    next.add(key);
  }
  expandedGroups.value = next;
}

function isExpanded(id) {
  return expandedGroups.value.has(String(id));
}

function goToOrder(orderId) {
  if (orderId) router.push(`/orders/${orderId}`);
}

function goToDispute(disputeId) {
  if (disputeId) router.push(`/disputes/${disputeId}`);
}

function goToSingleNotif(notif) {
  if (notif?.notificationId) router.push(`/notifications/${notif.notificationId}`);
}

async function fetchNotification() {
  if (!isLoggedIn.value || !idParam.value) return;
  try {
    loading.value = true;
    const response = await messageApi.getNotifications();
    const allNotifs = response.data || [];
    allNotifications.value = allNotifs;

    if (isTypeView.value) {
      notification.value = null;
      const typeNotifs = allNotifs.filter((n) => n.type === idParam.value);

      if (idParam.value === "ORDER_NOTIFICATION") {
        await buildOrderGroups(typeNotifs);
      } else if (idParam.value === "CONFLICT_NOTIFICATION") {
        await buildConflictGroups(typeNotifs);
      }

      const typeUnread = typeNotifs.filter((n) => !n.isRead);
      for (const n of typeUnread) {
        try { await messageApi.markNotificationAsRead(n.notificationId); } catch {}
      }
    } else {
      const found = allNotifs.find(
        (n) => String(n.notificationId) === String(idParam.value),
      );
      if (found) {
        notification.value = found;
        if (!found.isRead) await messageApi.markNotificationAsRead(idParam.value);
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
  if (link) router.push(link);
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
      const selectedItem = notificationsListRef.value?.querySelector("[data-selected]");
      if (selectedItem) {
        selectedItem.scrollIntoView({ behavior: "smooth", block: "nearest" });
      }
    }, 0);
  }
}

watch(idParam, () => {
  fetchNotification();
});

onMounted(() => {
  fetchNotification();
});
</script>

<template>
  <PageLayout to="/messages">
    <section class="design-shell">
      <section class="glass-card">
        <PageHeader
          :title="isOrderTypeView ? '订单通知' : isConflictTypeView ? '冲突通知' : '通知详情'"
          :showSearch="false"
        />

        <div v-if="loading" class="state-placeholder">
          <p>加载中...</p>
        </div>

        <div v-else-if="error" class="state-placeholder error">
          <p>{{ error }}</p>
        </div>

        <div v-else-if="!isLoggedIn" class="state-placeholder">
          <p>请先登录</p>
        </div>

        <!-- 信用通知（居中展示） -->
        <div v-else-if="notification && isCreditSystemNotification()" class="system-notification">
          <div class="system-icon">
            <component :is="getTypeIcon(notification.type)" size="80" fill="var(--color-primary)" />
          </div>
          <h2 class="system-title">{{ notification.title }}</h2>
          <p class="system-content">{{ notification.content }}</p>
          <p class="system-time">
            {{ new Date(notification.createdDate).toLocaleString("zh-CN") }}
          </p>
          <div class="action-buttons">
            <button v-if="getDetailLink()" @click="navigateToDetail()" class="primary-button">
              {{ getActionButtonText() }}
            </button>
          </div>
        </div>

        <!-- 单条通知详情 -->
        <div v-else-if="notification && !isTypeView" class="normal-notification">
          <div class="notification-header">
            <span class="notification-icon">
              <component :is="getTypeIcon(notification.type)" size="40" fill="var(--color-primary)" />
            </span>
            <div class="notification-title-group">
              <h2 class="notification-title">{{ notification.title }}</h2>
              <span class="notification-type-badge">{{ getTypeLabel(notification.type) }}</span>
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
            <button v-if="getDetailLink()" @click="navigateToDetail()" class="primary-button">
              {{ getActionButtonText() }}
            </button>
          </div>

          <div v-if="filteredNotifications.length > 1" class="notification-history">
            <h3 class="history-title">{{ getTypeLabel(notification.type) }}历史</h3>
            <div ref="notificationsListRef" class="history-list">
              <div
                v-for="notif in filteredNotifications"
                :key="notif.notificationId"
                class="history-item"
                :class="{ 'is-selected': notif.notificationId === notification.notificationId }"
                :data-selected="notif.notificationId === notification.notificationId"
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

        <!-- 订单通知：按订单号归并视图 -->
        <div v-else-if="isOrderTypeView" class="grouped-view">
          <div v-if="orderGroups.length === 0" class="empty-tip">暂无订单通知</div>

          <div
            v-for="group in orderGroups"
            :key="group.orderId || 'unknown'"
            class="notif-group"
          >
            <div class="notif-group-header">
              <div class="notif-group-summary" @click="toggleExpand(group.orderId)">
                <span class="expand-arrow">
                  <component :is="isExpanded(group.orderId) ? Down : Right" size="16" fill="currentColor" />
                </span>
                <div class="notif-group-info">
                  <div class="notif-group-top">
                    <span class="group-id">订单 #{{ group.orderId || '—' }}</span>
                    <span v-if="group.demandTitle" class="group-subtitle">{{ group.demandTitle }}</span>
                  </div>
                  <p class="latest-content">{{ group.latestNotif.content }}</p>
                  <span class="latest-time">{{ new Date(group.latestNotif.createdDate).toLocaleString("zh-CN") }}</span>
                </div>
              </div>
              <button
                v-if="group.orderId"
                class="secondary-button group-link-btn"
                type="button"
                @click="goToOrder(group.orderId)"
              >
                查看订单
              </button>
            </div>

            <div v-if="isExpanded(group.orderId)" class="notif-group-detail">
              <div
                v-for="notif in group.notifications"
                :key="notif.notificationId"
                class="group-notif-item"
                :class="{ 'is-unread': !notif.isRead }"
                @click="goToSingleNotif(notif)"
              >
                <div class="group-notif-header">
                  <span class="group-notif-title">{{ notif.title }}</span>
                  <span class="group-notif-time">{{ new Date(notif.createdDate).toLocaleString("zh-CN") }}</span>
                </div>
                <p class="group-notif-content">{{ notif.content }}</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 冲突通知：按纠纷号归并视图 -->
        <div v-else-if="isConflictTypeView" class="grouped-view">
          <div v-if="conflictGroups.length === 0" class="empty-tip">暂无冲突通知</div>

          <div
            v-for="group in conflictGroups"
            :key="group.disputeId || 'unknown'"
            class="notif-group"
          >
            <div class="notif-group-header">
              <div class="notif-group-summary" @click="toggleExpand(group.disputeId)">
                <span class="expand-arrow">
                  <component :is="isExpanded(group.disputeId) ? Down : Right" size="16" fill="currentColor" />
                </span>
                <div class="notif-group-info">
                  <div class="notif-group-top">
                    <span class="group-id">纠纷 #{{ group.disputeId || '—' }}</span>
                    <span v-if="group.reason" class="group-subtitle">{{ group.reason }}</span>
                  </div>
                  <p class="latest-content">{{ group.latestNotif.content }}</p>
                  <span class="latest-time">{{ new Date(group.latestNotif.createdDate).toLocaleString("zh-CN") }}</span>
                </div>
              </div>
              <button
                v-if="group.disputeId"
                class="secondary-button group-link-btn"
                type="button"
                @click="goToDispute(group.disputeId)"
              >
                查看纠纷
              </button>
            </div>

            <div v-if="isExpanded(group.disputeId)" class="notif-group-detail">
              <div
                v-for="notif in group.notifications"
                :key="notif.notificationId"
                class="group-notif-item"
                :class="{ 'is-unread': !notif.isRead }"
                @click="goToSingleNotif(notif)"
              >
                <div class="group-notif-header">
                  <span class="group-notif-title">{{ notif.title }}</span>
                  <span class="group-notif-time">{{ new Date(notif.createdDate).toLocaleString("zh-CN") }}</span>
                </div>
                <p class="group-notif-content">{{ notif.content }}</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 其他类型列表视图 -->
        <div v-else-if="isTypeView" class="type-list-view">
          <div class="notification-header">
            <span class="notification-icon">
              <component :is="getTypeIcon(idParam)" size="40" fill="var(--color-primary)" />
            </span>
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
              @click="goToSingleNotif(notif)"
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

        <!-- 空状态 -->
        <div v-else class="empty-state">
          <p>暂无相关通知</p>
          <button @click="goBack" class="secondary-button">返回</button>
        </div>
      </section>
    </section>
    <BackToTop />
  </PageLayout>
</template>

<style scoped>
.state-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  color: var(--color-text);
  gap: 12px;
}

.state-placeholder.error p {
  color: var(--error);
}

.system-notification {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 20px;
  gap: 16px;
  text-align: center;
}

.system-title {
  font-size: 1.5rem;
  color: var(--color-heading);
  margin: 0;
  font-weight: 700;
}

.system-content {
  font-size: 0.95rem;
  color: var(--color-text);
  max-width: 500px;
  line-height: 1.6;
  margin: 0;
}

.system-time {
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

/* 普通通知 */
.normal-notification {
  background: var(--bg-soft);
  border-radius: 12px;
  padding: 24px;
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
  font-size: 1.25rem;
  color: var(--color-heading);
  margin: 0 0 6px 0;
  font-weight: 700;
}

.notification-type-badge {
  display: inline-block;
  font-size: 0.75rem;
  background: var(--color-primary);
  color: white;
  padding: 2px 10px;
  border-radius: 999px;
}

.notification-body {
  margin: 16px 0;
}

.notification-text {
  font-size: 0.95rem;
  color: var(--color-text);
  line-height: 1.6;
  margin: 0 0 12px 0;
}

.related-info {
  display: flex;
  gap: 8px;
  padding: 8px 12px;
  background: var(--bg-card);
  border-radius: 8px;
  margin-bottom: 8px;
  font-size: 0.85rem;
}

.related-info .label {
  font-weight: 500;
  color: var(--color-text);
  flex-shrink: 0;
}

.related-info .value {
  color: var(--color-heading);
}

.notification-time {
  font-size: 0.8rem;
  color: var(--color-text-soft);
  margin: 0;
}

.action-buttons {
  display: flex;
  gap: 12px;
  margin-top: 20px;
  justify-content: center;
}

/* 历史列表 */
.notification-history {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid var(--line-default);
}

.history-title {
  padding: 0 0 12px;
  margin: 0;
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-text);
}

.history-list {
  max-height: 300px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.history-item {
  padding: 10px 14px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.history-item:hover {
  background: var(--bg-mute);
}

.history-item.is-selected {
  background: var(--color-primary-soft);
  border-left: 3px solid var(--color-primary);
}

.history-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 2px;
}

.history-item-title {
  font-size: 0.85rem;
  color: var(--color-heading);
  font-weight: 500;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread-badge {
  display: inline-block;
  padding: 1px 7px;
  background: var(--color-primary);
  color: white;
  border-radius: 4px;
  font-size: 0.7rem;
  font-weight: 600;
  flex-shrink: 0;
}

.history-item-time {
  font-size: 0.75rem;
  color: var(--color-text-soft);
}

/* 归并分组视图 */
.grouped-view {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notif-group {
  background: var(--bg-soft);
  border-radius: 12px;
  overflow: hidden;
}

.notif-group-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
}

.notif-group-summary {
  flex: 1;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  cursor: pointer;
  min-width: 0;
}

.expand-arrow {
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--color-text);
  transition: transform 0.2s ease;
}

.notif-group-info {
  flex: 1;
  min-width: 0;
}

.notif-group-top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}

.group-id {
  font-weight: 700;
  font-size: 0.9rem;
  color: var(--color-primary-hover);
  flex-shrink: 0;
}

.group-subtitle {
  font-size: 0.85rem;
  color: var(--color-heading);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.latest-content {
  margin: 0 0 4px;
  font-size: 0.85rem;
  color: var(--color-text);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.latest-time {
  font-size: 0.75rem;
  color: var(--color-text-soft);
}

.group-link-btn {
  flex-shrink: 0;
  min-height: 34px;
  padding: 0 14px;
  font-size: 0.8rem;
}

/* 展开的详情 */
.notif-group-detail {
  border-top: 1px solid var(--line-default);
  padding: 8px 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.group-notif-item {
  padding: 10px 14px;
  background: var(--bg-card);
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}

.group-notif-item:hover {
  background: var(--bg-mute);
}

.group-notif-item.is-unread {
  border-left: 3px solid var(--color-primary);
}

.group-notif-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 4px;
}

.group-notif-title {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--color-heading);
}

.group-notif-time {
  font-size: 0.75rem;
  color: var(--color-text-soft);
  flex-shrink: 0;
}

.group-notif-content {
  margin: 0;
  font-size: 0.82rem;
  color: var(--color-text);
  line-height: 1.5;
}

/* 非订单类型列表 */
.type-list-view .notification-header {
  margin-bottom: 16px;
}

.type-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.type-item {
  padding: 14px 16px;
  background: var(--bg-soft);
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
}

.type-item:hover {
  background: var(--bg-mute);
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
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-heading);
}

.type-item-time {
  font-size: 0.78rem;
  color: var(--color-text-soft);
  flex-shrink: 0;
}

.type-item-content {
  margin: 0;
  font-size: 0.85rem;
  color: var(--color-text);
  line-height: 1.5;
}

.empty-tip {
  text-align: center;
  color: var(--color-text-soft);
  padding: 24px 0;
  margin: 0;
  font-size: 0.9rem;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 40px 20px;
  color: var(--color-text);
}

</style>
