<script setup>
import { ref, onBeforeUnmount } from "vue";
import { useRouter } from "vue-router";
import { onWebSocketMessage } from "../services/websocket";

const router = useRouter();

const toasts = ref([]);
let toastId = 0;
const MAX_TOASTS = 5;
const AUTO_DISMISS_MS = 5000;
let unlisten = null;

// 根据 MessageType 获取图标
function getIcon(type) {
  const icons = {
    ORDER_NOTIFICATION: "📦",
    CREDIT_NOTIFICATION: "💰",
    CONFLICT_NOTIFICATION: "⚠️",
    SYSTEM_NOTIFICATION: "📬",
  };
  return icons[type] || "📬";
}

function addToast(notification) {
  const id = ++toastId;
  const toast = {
    id,
    notificationId: notification.notificationId,
    type: notification.type,
    title: notification.title,
    content: truncate(notification.content, 50),
    visible: true,
    timer: null,
  };

  // 启动自动消失定时器
  toast.timer = setTimeout(() => removeToast(id), AUTO_DISMISS_MS);

  toasts.value.unshift(toast);

  // 超出上限则移除最早的
  while (toasts.value.length > MAX_TOASTS) {
    const oldest = toasts.value.pop();
    clearTimer(oldest);
  }
}

function removeToast(id) {
  const index = toasts.value.findIndex((t) => t.id === id);
  if (index >= 0) {
    const toast = toasts.value[index];
    clearTimer(toast);
    toasts.value.splice(index, 1);
  }
}

function clearTimer(toast) {
  if (toast && toast.timer) {
    clearTimeout(toast.timer);
    toast.timer = null;
  }
}

function handleClick(toast) {
  removeToast(toast.id);
  router.push(`/notifications/${toast.notificationId}`);
}

function truncate(text, maxLen) {
  if (!text) return "";
  return text.length > maxLen ? text.slice(0, maxLen) + "…" : text;
}

// 监听 WebSocket 推送
unlisten = onWebSocketMessage((payload) => {
  if (payload.type === "notification" && payload.data) {
    addToast(payload.data);
  }
});

onBeforeUnmount(() => {
  toasts.value.forEach(clearTimer);
  if (unlisten) unlisten();
});
</script>

<template>
  <Teleport to="body">
    <div class="toast-container" aria-live="polite">
      <TransitionGroup name="toast">
        <div
          v-for="toast in toasts"
          :key="toast.id"
          class="toast-item"
          @click="handleClick(toast)"
        >
          <span class="toast-icon">{{ getIcon(toast.type) }}</span>
          <div class="toast-body">
            <span class="toast-title">{{ toast.title }}</span>
            <span class="toast-content">{{ toast.content }}</span>
          </div>
          <button
            class="toast-close"
            @click.stop="removeToast(toast.id)"
            title="关闭"
          >
            &times;
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.toast-container {
  position: fixed;
  top: 80px;
  right: 16px;
  z-index: 9999;
  display: flex;
  flex-direction: column;
  gap: 10px;
  pointer-events: none;
  max-width: 380px;
  width: calc(100% - 32px);
}

.toast-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 16px;
  background: white;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  cursor: pointer;
  pointer-events: auto;
  transition:
    transform 0.2s,
    box-shadow 0.2s;
  border-left: 4px solid #667eea;
}

.toast-item:hover {
  transform: translateX(-4px);
  box-shadow: 0 6px 24px rgba(0, 0, 0, 0.2);
}

.toast-icon {
  font-size: 28px;
  flex-shrink: 0;
  line-height: 1;
  margin-top: 2px;
}

.toast-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.toast-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.toast-content {
  font-size: 12px;
  color: #888;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.toast-close {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border: none;
  background: #f0f0f0;
  color: #999;
  border-radius: 50%;
  font-size: 16px;
  line-height: 1;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition:
    background 0.2s,
    color 0.2s;
  margin-top: 2px;
}

.toast-close:hover {
  background: #e74c3c;
  color: white;
}

/* TransitionGroup 动画 */
.toast-enter-active {
  animation: slideIn 0.35s ease-out;
}

.toast-leave-active {
  animation: slideOut 0.25s ease-in;
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateX(120%);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes slideOut {
  from {
    opacity: 1;
    transform: translateX(0);
  }
  to {
    opacity: 0;
    transform: translateX(120%);
  }
}

@media (max-width: 480px) {
  .toast-container {
    top: 70px;
    right: 8px;
    left: 8px;
    max-width: none;
    width: auto;
  }
}
</style>
