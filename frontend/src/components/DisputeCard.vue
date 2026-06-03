<script setup>
import { useRouter } from "vue-router";

const router = useRouter();
const props = defineProps({
  dispute: {
    type: Object,
    required: true,
  },
});

// 状态映射
const statusMap = {
  OPEN: { text: "投票中", class: "status--open" },
  PROCESSING: { text: "处理中", class: "status--processing" },
  RESOLVED: { text: "已解决", class: "status--resolved" },
  REJECTED: { text: "已驳回", class: "status--rejected" },
};

const goToUser = (userId) => {
  router.push(`/user/${userId}`);
};

const goToDemand = (demandId) => {
  router.push(`/demand/${demandId}`);
};
</script>

<template>
  <div class="dispute-card" @click="$emit('click')">
    <div class="card-header">
      <span :class="['status-badge', statusMap[dispute.status]?.class]">
        {{ statusMap[dispute.status]?.text || dispute.status }}
      </span>
      <h3 class="demand-title" @click.stop="goToDemand(dispute.demandId)">
        关联需求: {{ dispute.demandTitle || "未知需求" }}
      </h3>
    </div>

    <div class="vote-stats">
      <div class="vote-bar">
        <div
          class="bar-fill support"
          :style="{
            width:
              (dispute.supportingCount /
                (dispute.supportingCount + dispute.opposingCount || 1)) *
                100 +
              '%',
          }"
        ></div>
      </div>
      <div class="vote-labels">
        <span>支持投诉人: {{ dispute.supportingCount }}</span>
        <span>支持被投诉人: {{ dispute.opposingCount }}</span>
      </div>
    </div>

    <div class="party-info">
      <div class="user-info" @click.stop="goToUser(dispute.complainantId)">
        <span class="avatar">{{
          dispute.complainantNickname?.slice(0, 1) || "?"
        }}</span>
        <span>{{ dispute.complainantNickname }} (投诉人)</span>
      </div>
      <div class="divider-small">VS</div>
      <div class="user-info" @click.stop="goToUser(dispute.respondentId)">
        <span class="avatar">{{
          dispute.respondentNickname?.slice(0, 1) || "?"
        }}</span>
        <span>{{ dispute.respondentNickname }} (被投诉人)</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dispute-card {
  padding: 20px;
  background: var(--surface-card-translucent);
  border: 1px solid var(--color-border);
  border-radius: 18px;
  margin-bottom: 16px;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.dispute-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-medium);
}

.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.status-badge {
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 0.85rem;
  font-weight: 600;
}

.status--open {
  background: var(--color-primary-soft);
  color: var(--color-primary);
}
.status--resolved {
  background: var(--success-soft);
  color: var(--success-text);
}

.demand-title {
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--color-heading);
  margin: 0;
}

.demand-title:hover {
  color: var(--color-primary);
  text-decoration: underline;
}

.vote-stats {
  margin-bottom: 16px;
}

.vote-bar {
  height: 8px;
  background: var(--error-soft);
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 8px;
}

.bar-fill.support {
  height: 100%;
  background: var(--color-primary);
}

.vote-labels {
  display: flex;
  justify-content: space-between;
  font-size: 0.85rem;
  color: var(--color-text);
}

.party-info {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  padding-top: 12px;
  border-top: 1px dashed var(--color-border);
}

.user-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: grid;
  place-items: center;
  font-size: 1rem;
  font-weight: 700;
}

.divider-small {
  font-style: italic;
  font-weight: 900;
  color: var(--color-text-dim);
}
</style>
