<script setup>
import { useDialog } from "../composables/useDialog";

const { confirmState, closeConfirm } = useDialog();
</script>

<template>
  <Teleport to="body">
    <div v-if="confirmState.visible" class="confirm-overlay" @click.self="closeConfirm(false)">
      <div class="confirm-card">
        <h3 class="confirm-title">{{ confirmState.title }}</h3>
        <p class="confirm-message">{{ confirmState.message }}</p>
        <div class="confirm-actions">
          <button class="confirm-btn confirm-btn--cancel" @click="closeConfirm(false)">
            {{ confirmState.cancelText }}
          </button>
          <button
            :class="['confirm-btn', confirmState.danger ? 'confirm-btn--danger' : 'confirm-btn--primary']"
            @click="closeConfirm(true)"
          >
            {{ confirmState.confirmText }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.confirm-overlay {
  position: fixed;
  inset: 0;
  z-index: 1500;
  display: grid;
  place-items: center;
  background: rgba(0, 0, 0, 0.35);
  backdrop-filter: blur(4px);
  animation: overlayIn 0.2s ease;
}

.confirm-card {
  background: var(--bg-card, #fff);
  border-radius: 16px;
  padding: 28px 32px;
  min-width: 360px;
  max-width: 440px;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.18);
  animation: cardIn 0.25s ease;
}

.confirm-title {
  margin: 0 0 12px;
  font-size: 1.15rem;
  font-weight: 700;
  color: var(--color-heading, #333);
}

.confirm-message {
  margin: 0 0 24px;
  font-size: 0.95rem;
  color: var(--color-text, #666);
  line-height: 1.5;
}

.confirm-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.confirm-btn {
  padding: 10px 24px;
  border-radius: 10px;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
}

.confirm-btn--cancel {
  background: var(--bg-soft, #f5f5f5);
  color: var(--color-text, #666);
}

.confirm-btn--cancel:hover {
  background: var(--line-default, #e0e0e0);
}

.confirm-btn--primary {
  background: var(--color-primary, #1890ff);
  color: #fff;
}

.confirm-btn--primary:hover {
  filter: brightness(1.1);
}

.confirm-btn--danger {
  background: var(--error, #ff4d4f);
  color: #fff;
}

.confirm-btn--danger:hover {
  filter: brightness(1.1);
}

@keyframes overlayIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes cardIn {
  from { opacity: 0; transform: scale(0.92) translateY(-12px); }
  to { opacity: 1; transform: scale(1) translateY(0); }
}
</style>
