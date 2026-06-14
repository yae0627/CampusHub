<script setup>
import { useRouter, useRoute } from "vue-router";
import { ArrowLeft } from "@icon-park/vue-next";

const props = defineProps({
  to: { type: String, default: "/home" },
});

const router = useRouter();
const route = useRoute();

function goBack() {
  const from = route.query.from;
  if (from === "home") { router.push("/home"); return; }
  if (from === "profile") { router.push("/profile"); return; }
  if (from === "messages") { router.push("/messages"); return; }
  router.push(props.to);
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
    <slot />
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
}

.page-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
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
