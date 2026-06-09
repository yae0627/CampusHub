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
  <button class="back-floating" type="button" @click="goBack" title="返回">
    <ArrowLeft size="16" style="vertical-align: middle; transform: translateY(2.5px)" />
    <span>返回</span>
  </button>
</template>

<style scoped>
.back-floating {
  position: fixed;
  top: 16px;
  left: 16px;
  z-index: 50;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 14px;
  border: 1px solid var(--line-default);
  border-radius: 999px;
  background: var(--bg-card);
  color: var(--color-text);
  font-size: 0.88rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.back-floating:hover {
  border-color: var(--color-primary);
  color: var(--color-primary-hover);
  background: var(--color-primary-soft);
  box-shadow: var(--focus-ring);
}
</style>
