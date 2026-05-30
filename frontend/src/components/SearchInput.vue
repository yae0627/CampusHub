<script setup>
import { computed } from "vue";

const props = defineProps({
  modelValue: String,
  placeholder: {
    type: String,
    default: "搜索...",
  },
});

defineEmits(["update:modelValue", "search"]);
</script>

<template>
  <div class="search-input-container">
    <div class="search-input-wrapper">
      <span class="search-icon">🔍</span>
      <input
        :value="modelValue"
        @input="$emit('update:modelValue', $event.target.value)"
        @keyup.enter="$emit('search')"
        type="text"
        class="search-input"
        :placeholder="placeholder"
      />
      <!-- 清除按钮 (可选) -->
      <button
        v-if="modelValue"
        class="clear-button"
        type="button"
        @click="$emit('update:modelValue', '')"
      >
        ✕
      </button>
    </div>
  </div>
</template>

<style scoped>
.search-input-container {
  width: 100%;
}

.search-input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.search-icon {
  position: absolute;
  left: 12px;
  color: var(--color-text-soft);
  font-size: 14px;
}

.search-input {
  width: 100%;
  height: 44px;
  padding: 0 40px 0 40px;
  border-radius: 12px;
  border: 1px solid var(--line-default);
  background: var(--bg-card);
  color: var(--color-text);
  font-size: 0.95rem;
  transition: all 0.3s ease;
}

.search-input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 12px var(--color-primary-soft);
  background: white;
}

.clear-button {
  position: absolute;
  right: 12px;
  border: none;
  background: none;
  color: var(--color-text-soft);
  cursor: pointer;
  padding: 4px;
  font-size: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: all 0.2s;
}

.clear-button:hover {
  background: var(--bg-soft);
  color: var(--color-text);
}
</style>
