<script setup>
import { ref, onMounted, onUnmounted } from "vue";
import { ToTop } from "@icon-park/vue-next";

const props = defineProps({
  scrollTarget: { type: [Object, String], default: null },
});

const visible = ref(false);
let scrollEl = null;

function resolveScrollEl() {
  if (props.scrollTarget) {
    if (typeof props.scrollTarget === "string") {
      return document.querySelector(props.scrollTarget);
    }
    return props.scrollTarget;
  }
  // 兜底：查找 .page-content 或 .content-board
  return document.querySelector(".page-content") || document.querySelector(".content-board");
}

function onScroll() {
  if (!scrollEl) return;
  visible.value = scrollEl.scrollTop > 300;
}

function scrollToTop() {
  if (!scrollEl) return;
  scrollEl.scrollTo({ top: 0, behavior: "smooth" });
}

onMounted(() => {
  scrollEl = resolveScrollEl();
  if (scrollEl) {
    scrollEl.addEventListener("scroll", onScroll, { passive: true });
  }
});

onUnmounted(() => {
  if (scrollEl) {
    scrollEl.removeEventListener("scroll", onScroll);
  }
});
</script>

<template>
  <transition name="back-to-top">
    <button
      v-if="visible"
      class="back-to-top"
      type="button"
      title="返回顶部"
      @click="scrollToTop"
    >
      <ToTop size="20" fill="currentColor" style="vertical-align: middle; transform: translateY(2.5px)" />
    </button>
  </transition>
</template>

<style scoped>
.back-to-top {
  position: fixed;
  bottom: 32px;
  right: 32px;
  z-index: 100;
  width: 44px;
  height: 44px;
  border: 1px solid var(--line-default);
  border-radius: 50%;
  background: var(--bg-card);
  color: var(--color-primary-hover);
  cursor: pointer;
  display: grid;
  place-items: center;
  box-shadow: var(--shadow-card);
  transition: all 0.2s ease;
}

.back-to-top:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-strong);
  background: var(--color-primary-soft);
}

.back-to-top-enter-active,
.back-to-top-leave-active {
  transition: all 0.25s ease;
}

.back-to-top-enter-from,
.back-to-top-leave-to {
  opacity: 0;
  transform: translateY(12px);
}
</style>
