import SockJS from "sockjs-client";
import { Client } from "@stomp/stompjs";
import { getAuthToken } from "./httpClient";

let stompClient = null;
let subscriptions = {};
let connectionLog = [];
const listeners = new Set();

function log(msg, type = "info") {
  const entry = `[WS] ${msg}`;
  connectionLog.push(entry);
  if (connectionLog.length > 50) connectionLog.shift();
  if (type === "error") console.error(entry);
  else console.log(entry);
}

/**
 * 建立 WebSocket 连接并订阅通知与未读数。
 * @param {string} token JWT token
 */
export function connectWebSocket(token) {
  const resolvedToken = token || getAuthToken();
  if (!resolvedToken) {
    log("无 token，跳过连接");
    return;
  }

  // 如果已有活跃连接，不重复连接
  if (stompClient?.active) {
    log("已有活跃连接，跳过");
    return;
  }

  // 清理旧客户端
  if (stompClient) {
    try { stompClient.deactivate(); } catch {}
    stompClient = null;
  }

  log("正在连接 WebSocket...");

  const socket = new SockJS("/ws");
  stompClient = new Client({
    webSocketFactory: () => socket,
    connectHeaders: {
      Authorization: `Bearer ${resolvedToken}`,
    },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    debug: (str) => {
      if (str.includes("ERROR") || str.includes("error")) {
        log(`STOMP: ${str}`, "error");
      }
    },
    onConnect: () => {
      log("WebSocket 已连接，开始订阅");

      // 订阅通知（/user 前缀由 UserDestinationResolver 处理）
      subscriptions.notifications = stompClient.subscribe(
        "/user/queue/notifications",
        (message) => {
          try {
            const notification = JSON.parse(message.body);
            log(`收到通知: ${notification.type} - ${notification.title}`);
            notifyListeners({ type: "notification", data: notification });
          } catch (e) {
            log(`通知解析失败: ${e.message}`, "error");
          }
        },
      );

      // 订阅实时消息
      subscriptions.messages = stompClient.subscribe(
        "/user/queue/messages",
        (message) => {
          try {
            const data = JSON.parse(message.body);
            if (data.isRecalled) return; // 撤回不弹 toast
            log(`收到消息: from ${data.senderName || data.senderId}`);
            notifyListeners({ type: "new-message", data });
          } catch (e) {
            log(`消息解析失败: ${e.message}`, "error");
          }
        },
      );

      // 订阅未读数
      subscriptions.unreadCount = stompClient.subscribe(
        "/user/queue/unread-count",
        (message) => {
          try {
            const payload = JSON.parse(message.body);
            notifyListeners({ type: "unread-count", data: payload });
          } catch (e) {
            log(`未读数解析失败: ${e.message}`, "error");
          }
        },
      );

      log("所有订阅已完成");
    },
    onDisconnect: () => {
      log("WebSocket 已断开，将自动重连");
    },
    onStompError: (frame) => {
      log(`STOMP 错误: ${frame.headers?.["message"] || "未知错误"}`, "error");
    },
    onWebSocketClose: () => {
      log("WebSocket 连接关闭");
    },
  });

  stompClient.activate();
}

/**
 * 断开 WebSocket 连接。
 */
export function disconnectWebSocket() {
  log("主动断开 WebSocket");
  if (stompClient) {
    stompClient.deactivate();
    stompClient = null;
  }
  subscriptions = {};
}

/**
 * 获取连接日志（调试用）。
 */
export function getConnectionLog() {
  return [...connectionLog];
}

/**
 * 检查是否已连接。
 */
export function isConnected() {
  return stompClient?.active === true;
}

/**
 * 注册消息监听器。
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
      log(`回调执行失败: ${e.message}`, "error");
    }
  });
}
