<script setup>
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";

const route = useRoute();
const router = useRouter();

const pageTitle = computed(() => route.meta?.title || "功能页面");

function goHome() {
  router.push("/home");
}
</script>

<template>
  <main class="placeholder-page">
    <section class="placeholder-card">
      <p class="eyebrow">CampusHub</p>
      <h1>{{ pageTitle }}</h1>
      <p>当前功能还没有开发，以后再来探索吧</p>
      <button class="primary-button" type="button" @click="goHome">
        返回主页
      </button>
    </section>
  </main>
</template>

<style scoped>
.placeholder-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(
      circle at top left,
      var(--surface-glow-top),
      transparent 36%
    ),
    radial-gradient(
      circle at bottom right,
      var(--surface-glow-bottom),
      transparent 32%
    ),
    linear-gradient(
      160deg,
      var(--surface-gradient-start) 0%,
      var(--surface-gradient-mid) 52%,
      var(--surface-gradient-end) 100%
    );
}

.placeholder-card {
  width: min(100%, 560px);
  position: relative;
  overflow: hidden;
  padding: 36px 32px 30px;
  border: 1px solid var(--color-border);
  border-radius: 28px;
  background: var(--surface-card-translucent);
  box-shadow: var(--shadow-strong);
  backdrop-filter: blur(16px);
  text-align: center;
}

.placeholder-card::before {
  content: "";
  position: absolute;
  inset: 0 auto auto 0;
  width: 100%;
  height: 8px;
  background: linear-gradient(
    90deg,
    var(--color-primary) 0%,
    var(--color-primary-hover) 46%,
    var(--brand-accent) 100%
  );
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 0.78rem;
  font-weight: 700;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: var(--color-text);
}

h1 {
  margin: 0;
  font-size: 2rem;
  line-height: 1.2;
  font-weight: 700;
  color: var(--color-heading);
}

p {
  margin-top: 12px;
  color: var(--color-text);
}

.primary-button {
  margin-top: 18px;
  min-height: 48px;
  border: 0;
  border-radius: 999px;
  font-size: 0.98rem;
  font-weight: 700;
  cursor: pointer;
  color: var(--text-inverse);
  background: linear-gradient(
    135deg,
    var(--color-primary) 0%,
    var(--color-primary-hover) 100%
  );
  box-shadow: var(--shadow-primary);
  padding: 0 24px;
}
</style>
