<template>
  <router-view />
  <ToastNotification />
</template>

<script setup>
import { watch, onMounted } from "vue";
import { useAuth } from "./composables/useAuth";
import { connectWebSocket, disconnectWebSocket } from "./services/websocket";
import { getAuthToken } from "./services/httpClient";
import ToastNotification from "./components/ToastNotification.vue";

const { isLoggedIn } = useAuth();

// 登录状态变化时自动连接/断开 WebSocket
watch(isLoggedIn, (loggedIn) => {
  if (loggedIn) {
    connectWebSocket(getAuthToken());
  } else {
    disconnectWebSocket();
  }
});

// 页面加载时如果已登录则建立连接
onMounted(() => {
  if (isLoggedIn.value) {
    connectWebSocket(getAuthToken());
  }
});
</script>

<style>
body {
  margin: 0;
  font-family: Arial, sans-serif;
  background-color: #f9f9f9;
}
</style>
