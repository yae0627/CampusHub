<script setup>
import { ArrowLeft } from "@icon-park/vue-next";
import SearchInput from "./SearchInput.vue";

defineProps({
  title: String,
  description: String,
  showSearch: {
    type: Boolean,
    default: true,
  },
  showBackButton: {
    type: Boolean,
    default: false,
  },
  modelValue: String,
  placeholder: {
    type: String,
    default: "搜索感兴趣的内容...",
  },
});

defineEmits(["update:modelValue", "search", "back"]);
</script>

<template>
  <div class="page-header">
    <div class="header-left">
      <button
        v-if="showBackButton"
        @click="$emit('back')"
        class="back-button"
        title="返回"
      >
        <ArrowLeft size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 返回
      </button>
      <h1 class="page-title">{{ title }}</h1>
      <p v-if="description" class="page-desc">{{ description }}</p>
    </div>

    <div v-if="showSearch" class="search-box">
      <SearchInput
        :model-value="modelValue"
        @update:model-value="$emit('update:modelValue', $event)"
        @search="$emit('search', $event)"
        :placeholder="placeholder"
      />
    </div>

    <slot name="extra"></slot>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  gap: 20px;
  padding: 16px 20px;
  position: relative;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: 1;
}

.back-button {
  background: transparent;
  border: none;
  color: white;
  font-size: 14px;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background-color 0.2s;
  white-space: nowrap;
}

.back-button:hover {
  background-color: rgba(255, 255, 255, 0.2);
}

.page-title {
  font-size: 1.8rem;
  font-weight: 800;
  color: var(--color-heading);
  margin: 0;
}

.page-desc {
  margin: 4px 0 0;
  color: var(--color-text-soft);
  font-size: 0.95rem;
}

.search-box {
  flex: 1;
  max-width: 400px;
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
  padding: 0 16px 0 40px;
  border-radius: 12px;
  border: 1px solid var(--line-default);
  background: var(--bg-card);
  color: var(--color-text);
  font-size: 0.95rem;
  transition: all 0.2s ease;
}

.search-input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px var(--color-primary-soft);
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .search-box {
    width: 100%;
    max-width: none;
  }
}
</style>
