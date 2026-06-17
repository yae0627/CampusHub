<script setup>
import { computed, ref, onMounted, onUnmounted } from "vue";

const props = defineProps({
  item: {
    type: Object,
    required: true,
  },
});

const emit = defineEmits(["click", "authorClick"]);

const statusClass = (status) => {
  if (status === "已完成" || status === "COMPLETED") return "status--done";
  if (status === "已取消" || status === "CANCELED" || status === "纠纷中" || status === "IN_DISPUTE") return "status--cancel";
  if (status === "待评价" || status === "PENDING_REVIEW") return "status--wait";
  return "status--run";
};

const now = ref(Date.now());
let timer = null;

onMounted(() => {
  if (props.item?.pendingReviewDate) {
    timer = setInterval(() => { now.value = Date.now(); }, 60000);
  }
});

onUnmounted(() => {
  if (timer) clearInterval(timer);
});

const reviewRemainingText = computed(() => {
  if (!props.item?.pendingReviewDate) return null;
  const deadline = new Date(new Date(props.item.pendingReviewDate).getTime() + 48 * 60 * 60 * 1000);
  const diff = deadline.getTime() - now.value;
  if (diff <= 0) return "已截止";
  const totalHours = Math.floor(diff / (1000 * 60 * 60));
  const days = Math.floor(totalHours / 24);
  const hours = totalHours % 24;
  return days > 0 ? `剩余${days}天${hours}小时` : `剩余${hours}小时`;
});

const isUrgent = computed(() => {
  if (!props.item?.pendingReviewDate) return false;
  const deadline = new Date(new Date(props.item.pendingReviewDate).getTime() + 48 * 60 * 60 * 1000);
  const diff = deadline.getTime() - now.value;
  return diff > 0 && diff < 6 * 60 * 60 * 1000;
});

const handleCardClick = () => {
  emit("click", props.item);
};

const handleUserClick = (e, userId) => {
  e.stopPropagation();
  if (userId) {
    emit("authorClick", userId);
  }
};

// 订单卡片通常点击跳转详情，或者显示角色信息
const roleLabel = computed(
  () => props.item.author || (props.item.publisherId ? "关联订单" : "订单详情"),
);
</script>

<template>
  <article class="order-card" @click="handleCardClick">
    <div class="order-header">
      <span class="order-no">#{{ item.orderNo || item.id }}</span>
      <div class="status-row">
        <span :class="['status-badge', statusClass(item.status)]">{{
          item.status
        }}</span>
        <span v-if="reviewRemainingText" :class="['countdown-badge', { urgent: isUrgent }]">
          {{ isUrgent ? '⚠ ' : '' }}{{ reviewRemainingText }}
        </span>
      </div>
    </div>

    <div class="order-content">
      <h3 class="order-title">{{ item.title }}</h3>

      <!-- 双方信息展示 -->
      <div class="party-info">
        <div
          class="party-item"
          @click="handleUserClick($event, item.publisherId)"
        >
          <div class="party-avatar">甲</div>
          <span class="party-label">需求方:</span>
          <span class="party-name">{{ item.publisherName || "发布方" }}</span>
        </div>
        <div class="party-item" @click="handleUserClick($event, item.takerId)">
          <div class="party-avatar party-avatar--taker">乙</div>
          <span class="party-label">服务方:</span>
          <span class="party-name">{{
            item.takerName || (item.status === "待接单" ? "等待中" : "服务方")
          }}</span>
        </div>
      </div>

      <div class="order-meta">
        <div class="meta-item reward" v-if="item.reward">
          <span class="meta-label">报酬</span>
          <span class="meta-value">{{ item.reward }}</span>
        </div>
        <div class="meta-item location" v-if="item.location">
          <span class="meta-label">地点</span>
          <span class="meta-value">{{ item.location }}</span>
        </div>
      </div>
    </div>

    <div class="order-footer">
      <span class="role-tag">{{ roleLabel }}</span>
      <span class="time-label" v-if="item.publishedAt">{{
        item.publishedAt
      }}</span>
      <button class="detail-btn">查看详情</button>
    </div>
  </article>
</template>

<style scoped>
.order-card {
  background: white;
  border: 1px solid var(--line-default);
  border-radius: 16px;
  padding: 16px;
  transition: all 0.2s ease;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 12px;
  break-inside: avoid;
  margin-bottom: 16px;
}

.order-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 4px 12px rgba(67, 97, 238, 0.1);
  transform: translateY(-2px);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.order-no {
  font-family: monospace;
  font-size: 0.8rem;
  color: var(--color-text-soft);
  background: var(--bg-soft);
  padding: 2px 8px;
  border-radius: 6px;
}

.status-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.status-badge {
  font-size: 0.75rem;
  padding: 4px 10px;
  border-radius: 20px;
  font-weight: 600;
}

.countdown-badge {
  font-size: 0.7rem;
  padding: 3px 8px;
  border-radius: 20px;
  font-weight: 600;
  background: #e8f5e9;
  color: #2e7d32;
}

.countdown-badge.urgent {
  background: #fce4ec;
  color: #c62828;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.status--done {
  background: #dcfce7;
  color: #166534;
}
.status--run {
  background: var(--color-primary-soft);
  color: var(--color-primary);
}
.status--wait {
  background: #fef3c7;
  color: #92400e;
}
.status--cancel {
  background: #fee2e2;
  color: #991b1b;
}

.order-title {
  margin: 0 0 12px;
  font-size: 1rem;
  font-weight: 700;
  color: var(--color-heading);
  line-height: 1.4;
}

.party-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
  padding: 10px;
  background: var(--bg-soft);
  border-radius: 12px;
}

.party-item {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.party-item:hover .party-name {
  color: var(--color-primary);
}

.party-avatar {
  width: 24px;
  height: 24px;
  background: #4361ee20;
  color: var(--color-primary);
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 0.7rem;
  font-weight: 800;
  flex-shrink: 0;
}

.party-avatar--taker {
  background: #10b98120;
  color: #10b981;
}

.party-label {
  font-size: 0.75rem;
  color: var(--color-text-soft);
  white-space: nowrap;
}

.party-name {
  font-size: 0.85rem;
  color: var(--color-text);
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s;
}

.order-meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 4px;
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.meta-label {
  font-size: 0.7rem;
  color: var(--color-text-soft);
}

.meta-value {
  font-size: 0.85rem;
  color: var(--color-text);
  font-weight: 500;
}

.reward .meta-value {
  color: #f59e0b;
  font-weight: 700;
}

.order-footer {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--line-default);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.role-tag {
  font-size: 0.75rem;
  color: var(--color-primary);
  background: var(--color-primary-soft);
  padding: 2px 8px;
  border-radius: 4px;
}

.time-label {
  font-size: 0.75rem;
  color: var(--color-text-soft);
}

.detail-btn {
  font-size: 0.75rem;
  color: var(--color-text-soft);
  background: none;
  border: none;
  cursor: pointer;
  text-decoration: underline;
}

.detail-btn:hover {
  color: var(--color-primary);
}
</style>
