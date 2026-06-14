<template>
  <router-view />
  <ToastNotification />
  <Toast />
  <ConfirmModal />
</template>

<script setup>
import { watch, onMounted, onUnmounted } from "vue";
import { useRouter } from "vue-router";
import { connectWebSocket, disconnectWebSocket } from "./services/websocket";
import { getAuthToken, isLoggedIn } from "./services/httpClient";
import { getConnectionLog, isConnected } from "./services/websocket";

// 暴露调试接口到浏览器控制台
window.__wsDebug = { getConnectionLog, isConnected };
import ToastNotification from "./components/ToastNotification.vue";
import Toast from "./components/Toast.vue";
import ConfirmModal from "./components/ConfirmModal.vue";

const router = useRouter();

let wsConnected = false;

function maybeConnect() {
  const hasToken = isLoggedIn();
  if (hasToken && !wsConnected) {
    connectWebSocket(getAuthToken());
    wsConnected = true;
  } else if (!hasToken && wsConnected) {
    disconnectWebSocket();
    wsConnected = false;
  }
}

// 每次路由跳转后检查 token 状态
const unguard = router.afterEach(() => maybeConnect());

onMounted(() => maybeConnect());

onUnmounted(() => {
  unguard();
  disconnectWebSocket();
});
</script>

<style>
body {
  margin: 0;
  font-family: Arial, sans-serif;
  background-color: #f9f9f9;
}
</style>
