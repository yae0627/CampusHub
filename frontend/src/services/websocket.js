import SockJS from "sockjs-client";
import { Client } from "@stomp/stompjs";
import { getAuthToken } from "./httpClient";

let stompClient = null;
let subscriptions = {};
let reconnectTimer = null;
const listeners = new Set();

/**
 * 建立 WebSocket 连接并订阅通知与未读数。
 * @param {string} token JWT token
 */
export function connectWebSocket(token) {
  if (stompClient && stompClient.active) return;

  const resolvedToken = token || getAuthToken();
  if (!resolvedToken) return;

  const socket = new SockJS("/ws");
  stompClient = new Client({
    webSocketFactory: () => socket,
    connectHeaders: {
      Authorization: `Bearer ${resolvedToken}`,
    },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      console.log("[WebSocket] 已连接");

      // 订阅通知推送
      subscriptions.notifications = stompClient.subscribe(
        "/user/queue/notifications",
        (message) => {
          try {
            const notification = JSON.parse(message.body);
            notifyListeners({ type: "notification", data: notification });
          } catch (e) {
            console.error("[WebSocket] 通知解析失败", e);
          }
        },
      );

      // 订阅未读数推送
      subscriptions.unreadCount = stompClient.subscribe(
        "/user/queue/unread-count",
        (message) => {
          try {
            const payload = JSON.parse(message.body);
            notifyListeners({ type: "unread-count", data: payload });
          } catch (e) {
            console.error("[WebSocket] 未读数解析失败", e);
          }
        },
      );
    },
    onDisconnect: () => {
      console.log("[WebSocket] 已断开");
    },
    onStompError: (frame) => {
      console.error("[WebSocket] STOMP 错误", frame.headers["message"]);
    },
  });

  stompClient.activate();
}

/**
 * 断开 WebSocket 连接。
 */
export function disconnectWebSocket() {
  if (stompClient) {
    stompClient.deactivate();
    stompClient = null;
  }
  subscriptions = {};
  if (reconnectTimer) {
    clearTimeout(reconnectTimer);
    reconnectTimer = null;
  }
}

/**
 * 注册消息监听器。
 * @param {Function} callback 收到消息时的回调
 * @returns {Function} 取消注册的函数
 */
export function onWebSocketMessage(callback) {
  listeners.add(callback);
  return () => listeners.delete(callback);
}

function notifyListeners(payload) {
  listeners.forEach((cb) => {
    try {
      cb(payload);
    } catch (e) {
      console.error("[WebSocket] 回调执行失败", e);
    }
  });
}
