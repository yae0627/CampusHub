<script setup>
import { CheckOne, CloseSmall, Info, Caution } from "@icon-park/vue-next";
import { useDialog } from "../composables/useDialog";

const { toasts } = useDialog();

const iconMap = {
  success: CheckOne,
  error: CloseSmall,
  warning: Caution,
  info: Info,
};

const typeColors = {
  success: "#52c41a",
  error: "#ff4d4f",
  warning: "#faad14",
  info: "#1890ff",
};
</script>

<template>
  <Teleport to="body">
    <div class="toast-container">
      <TransitionGroup name="toast">
        <div
          v-for="t in toasts"
          :key="t.id"
          class="toast-item"
          :style="{ '--toast-color': typeColors[t.type] || typeColors.info }"
        >
          <component :is="iconMap[t.type] || iconMap.info" :size="18" :fill="typeColors[t.type] || typeColors.info" />
          <span>{{ t.message }}</span>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.toast-container {
  position: fixed;
  top: 20px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 2000;
  display: flex;
  flex-direction: column;
  gap: 8px;
  pointer-events: none;
}

.toast-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  background: var(--bg-card, #fff);
  border: 1px solid var(--toast-color);
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.12);
  font-size: 0.92rem;
  font-weight: 500;
  color: var(--color-heading, #333);
  white-space: nowrap;
  pointer-events: auto;
  border-left: 4px solid var(--toast-color);
}

.toast-enter-active {
  transition: all 0.3s ease;
}

.toast-leave-active {
  transition: all 0.25s ease;
}

.toast-enter-from {
  opacity: 0;
  transform: translateY(-16px);
}

.toast-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
