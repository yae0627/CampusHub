<script setup>
import { useRouter, useRoute } from "vue-router";
import { ArrowLeft } from "@icon-park/vue-next";

const props = defineProps({
  to: { type: String, default: "/home" },
});

const router = useRouter();
const route = useRoute();

function restoreHomeState() {
  const saved = sessionStorage.getItem("homeViewState");
  if (!saved) return null;
  try {
    const state = JSON.parse(saved);
    const query = {};
    if (state.tab) query.tab = state.tab;
    if (state.search) query.search = state.search;
    if (state.tags && state.tags.length) query.tags = state.tags.join(",");
    return query;
  } catch {
    return null;
  }
}

function goBack() {
  // 有浏览器历史 → 返回上一级
  if (window.history.length > 1) {
    router.back();
    return;
  }
  // 无历史（直接访问）→ 回退到指定页面
  if (props.to === "/home") {
    const query = restoreHomeState();
    router.push(query && Object.keys(query).length > 0
      ? { path: "/home", query }
      : "/home");
  } else {
    router.push(props.to);
  }
}
</script>

<template>
  <div class="page-layout">
    <header class="page-bar">
      <button class="page-bar__back" type="button" @click="goBack" title="返回">
        <ArrowLeft size="16" style="vertical-align: middle; transform: translateY(2.5px)" />
        <span>返回</span>
      </button>
      <slot name="actions" />
    </header>
    <div class="page-content">
      <slot />
    </div>
  </div>
</template>

<script>
export default { name: "PageLayout" };
</script>

<style scoped>
.page-layout {
  height: 100dvh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.page-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  flex-shrink: 0;
}

.page-content {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.page-bar__back {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 14px;
  border: 1px solid var(--line-default);
  border-radius: 999px;
  background: var(--bg-soft);
  color: var(--color-text);
  font-size: 0.88rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}

.page-bar__back:hover {
  border-color: var(--color-primary);
  color: var(--color-primary-hover);
  background: var(--color-primary-soft);
  box-shadow: var(--focus-ring);
}
</style>
