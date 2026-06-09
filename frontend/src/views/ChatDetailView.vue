<script setup>
import { ref, computed, onMounted, onUpdated, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import PageHeader from "../components/PageHeader.vue";
import { Undo, Delete } from "@icon-park/vue-next";
import BackFloating from "../components/BackFloating.vue";
import { useAuth } from "../composables/useAuth";
import messageApi from "../services/messageApi";

// ===== 路由和用户认证 =====
const router = useRouter();
const route = useRoute();
const { isLoggedIn, userProfile } = useAuth();

// ===== 数据状态 =====
const messages = ref([]);
const messageContent = ref("");
const loading = ref(false);
const error = ref(null);
const showMoreOptions = ref(false);
const messagesContainer = ref(null);

// ===== 计算属性 =====
const participantId = computed(() => route.params.participantId);
const participantName = computed(() => {
  // 从第一条消息中获取对方的名字
  if (messages.value.length > 0) {
    const userId = userProfile.userId || "";
    const otherUserMessage = messages.value.find(
      (msg) => msg.senderId !== userId,
    );
    if (otherUserMessage) {
      return otherUserMessage.senderName;
    }
  }
  return "聊天";
});

// ===== 辅助函数 =====
function isMessageRecalled(message) {
  // 撤回：双方都看不到消息
  return message.isRecalled === true;
}

function isMessageDeletedByMe(message) {
  // 删除：仅当前用户看不到消息
  if (!message.deletedByUserIds) return false;
  return message.deletedByUserIds.includes(userProfile.userId);
}
function formatTime(dateStr) {
  const date = new Date(dateStr);
  // 使用固定的系统参考时间来计算相对时间（与模拟数据的时间相同）
  const now = new Date("2026-05-22T16:00:00Z");
  const diffMs = now - date;
  const diffMins = Math.floor(diffMs / 60000);
  const diffHours = Math.floor(diffMs / 3600000);
  const diffDays = Math.floor(diffMs / 86400000);

  if (diffMins < 1) return "刚刚";
  if (diffMins < 60) return `${diffMins}分钟前`;
  if (diffHours < 24) return `${diffHours}小时前`;
  if (diffDays < 7) return `${diffDays}天前`;

  // 显示日期时间
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  const hours = String(date.getHours()).padStart(2, "0");
  const mins = String(date.getMinutes()).padStart(2, "0");
  return `${month}-${day} ${hours}:${mins}`;
}

function canRecallMessage(message) {
  // 检查是否在发送后2分钟内
  const now = new Date();
  const createdTime = new Date(message.createdDate);
  const diffMs = now - createdTime;
  const twoMinutesMs = 2 * 60 * 1000;
  return diffMs < twoMinutesMs;
}

async function fetchMessages() {
  if (!isLoggedIn.value || !participantId.value) return;

  try {
    loading.value = true;
    error.value = null;
    const response = await messageApi.getConversationMessages(
      participantId.value,
    );
    messages.value = response.data?.messages || [];

    // 自动滚动到底部
    setTimeout(() => scrollToBottom(), 0);

    // 标记会话所有消息为已读（独立 try-catch，失败不影响消息显示）
    const conversationId = response.data?.conversationId;
    if (conversationId) {
      try {
        await messageApi.markConversationAsRead(conversationId);
      } catch (e) {
        console.warn("标记消息已读失败", e);
      }
    }
  } catch (err) {
    error.value = err.message || "加载消息失败";
    console.error("Failed to fetch messages:", err);
  } finally {
    loading.value = false;
  }
}

async function sendMessage() {
  const content = messageContent.value.trim();
  if (!content) return;

  try {
    loading.value = true;
    error.value = null;
    await messageApi.sendMessage(participantId.value, content);
    messageContent.value = "";
    // 重新加载消息列表
    await fetchMessages();
  } catch (err) {
    error.value = err.message || "发送消息失败";
    console.error("Failed to send message:", err);
  } finally {
    loading.value = false;
  }
}

async function handleDeleteMessage(message) {
  if (confirm("确定要删除这条消息吗？")) {
    try {
      await messageApi.deleteMessage(message.messageId);
      await fetchMessages();
    } catch (err) {
      error.value = err.message || "删除消息失败";
      console.error("Failed to delete message:", err);
    }
  }
}

async function handleRecallMessage(message) {
  if (!canRecallMessage(message)) {
    alert("消息发送超过2分钟，无法撤回");
    return;
  }

  if (confirm("确定要撤回这条消息吗？")) {
    try {
      await messageApi.recallMessage(message.messageId);
      await fetchMessages();
    } catch (err) {
      error.value = err.message || "撤回消息失败";
      console.error("Failed to recall message:", err);
    }
  }
}

async function handleClearChat() {
  if (confirm("确定要清空与这个用户的所有对话吗？此操作不可撤销。")) {
    try {
      // 清空本地消息数组
      messages.value = [];
      showMoreOptions.value = false;
      // 实际项目中这里可能需要调用后端API
    } catch (err) {
      error.value = err.message || "清空对话失败";
      console.error("Failed to clear chat:", err);
    }
  }
}

function scrollToBottom() {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight;
  }
}

function goBack() {
  router.push("/messages");
}

// ===== 生命周期 =====
onMounted(() => {
  fetchMessages();
});

// 消息更新后自动滚动到底部
onUpdated(() => {
  scrollToBottom();
});

// 参与者改变时重新加载
watch(participantId, () => {
  fetchMessages();
});
</script>

<template>
  <div class="chat-detail-container">
    <!-- 顶部导航 -->
    <BackFloating to="/messages" />
    <PageHeader
      :title="participantName"
      :showSearch="false"
    >
      <template #extra>
        <button
          class="icon-button"
          @click="showMoreOptions = !showMoreOptions"
          title="更多选项"
        >
          ⋮
        </button>
        <div v-if="showMoreOptions" class="more-options-menu">
          <button @click="handleClearChat"><Delete size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 清空对话</button>
        </div>
      </template>
    </PageHeader>

    <!-- 错误状态 -->
    <div v-if="error" class="error-state">
      <p>{{ error }}</p>
      <button @click="fetchMessages" class="btn-retry">重新加载</button>
    </div>

    <!-- 未登录状态 -->
    <div v-else-if="!isLoggedIn" class="not-logged-in">
      <p>请先登录</p>
      <router-link to="/auth" class="btn-primary">前往登录</router-link>
    </div>

    <!-- 正常内容 -->
    <div v-else class="chat-content">
      <!-- 消息列表 -->
      <div class="messages-area" ref="messagesContainer">
        <div v-if="messages.length === 0" class="empty-messages">
          <p>暂无消息，开始聊天吧</p>
        </div>
        <div
          v-for="message in messages"
          :key="message.messageId"
          class="message-item"
          :class="{
            'is-own': message.senderId === userProfile.userId,
            'is-recalled': isMessageRecalled(message),
            'is-deleted-by-me': isMessageDeletedByMe(message),
          }"
          :data-sender="message.senderId"
          :data-user="userProfile.userId"
        >
          <!-- 被撤回的消息 - 显示提示行 -->
          <div v-if="isMessageRecalled(message)" class="message-status-line">
            <span class="status-text">消息已撤回</span>
          </div>

          <!-- 被当前用户删除的消息 - 显示提示行 -->
          <div
            v-else-if="isMessageDeletedByMe(message)"
            class="message-status-line"
          >
            <span class="status-text">消息已删除</span>
          </div>

          <!-- 正常消息 -->
          <div v-else class="message-wrapper">
            <!-- 头像和基本信息 -->
            <div class="message-header">
              <span class="sender-name">{{ message.senderName }}</span>
              <span class="message-time">{{
                formatTime(message.createdDate)
              }}</span>
            </div>

            <!-- 消息内容 -->
            <div class="message-bubble">
              <span>{{ message.content }}</span>
            </div>

            <!-- 消息操作（仅自己的消息） -->
            <div
              v-if="message.senderId === userProfile.userId"
              class="message-actions"
            >
              <button
                @click="handleRecallMessage(message)"
                :disabled="!canRecallMessage(message)"
                :title="
                  canRecallMessage(message)
                    ? '撤回消息'
                    : '消息超过2分钟无法撤回'
                "
                class="action-button"
              >
                <Undo size="12" style="vertical-align: middle; transform: translateY(2.5px)" /> 撤回
              </button>
              <button
                @click="handleDeleteMessage(message)"
                title="删除消息"
                class="action-button"
              >
                <Delete size="12" style="vertical-align: middle; transform: translateY(2.5px)" /> 删除
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="input-area">
        <div class="input-wrapper">
          <textarea
            v-model="messageContent"
            @keydown.enter.ctrl="sendMessage"
            placeholder="输入消息... (Ctrl+Enter 发送)"
            class="message-input"
          ></textarea>
          <button
            @click="sendMessage"
            :disabled="!messageContent.trim()"
            class="send-button"
          >
            发送
          </button>
        </div>
        <div class="input-tip">Ctrl+Enter 快速发送</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-detail-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  font-family:
    -apple-system, BlinkMacSystemFont, "Segoe UI", "Microsoft YaHei", sans-serif;
}

/* ===== 顶部导航 ===== */
:deep(.page-header) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 10;
}

.icon-button {
  background: transparent;
  border: none;
  font-size: 24px;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background-color 0.2s;
}

.icon-button:hover {
  background-color: rgba(255, 255, 255, 0.2);
}

.more-options-menu {
  position: absolute;
  top: 100%;
  right: 0;
  background: white;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  overflow: hidden;
  margin-top: 8px;
  z-index: 20;
}

.more-options-menu button {
  display: block;
  width: 100%;
  padding: 12px 16px;
  border: none;
  background: transparent;
  cursor: pointer;
  text-align: left;
  font-size: 14px;
  color: #333;
  transition: background-color 0.2s;
}

.more-options-menu button:hover {
  background-color: #f5f5f5;
}

/* ===== 内容区 ===== */
.chat-content {
  display: flex;
  flex-direction: column;
  flex: 1;
  overflow: hidden;
}

.error-state,
.not-logged-in {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 20px;
  color: #666;
}

.error-state p {
  font-size: 16px;
  color: #e74c3c;
}

.btn-retry,
.btn-primary {
  padding: 10px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: opacity 0.2s;
}

.btn-retry:hover,
.btn-primary:hover {
  opacity: 0.9;
}

/* ===== 消息区域 ===== */
.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  scroll-behavior: smooth;
}

.messages-area::-webkit-scrollbar {
  width: 8px;
}

.messages-area::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.1);
}

.messages-area::-webkit-scrollbar-thumb {
  background: rgba(102, 126, 234, 0.4);
  border-radius: 4px;
}

.messages-area::-webkit-scrollbar-thumb:hover {
  background: rgba(102, 126, 234, 0.6);
}

.empty-messages {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 16px;
}

.message-item {
  display: flex;
  gap: 12px;
  animation: messageSlideIn 0.3s ease;
  align-items: flex-end;
}

.message-item.is-own {
  flex-direction: row-reverse;
}

.message-item.is-recalled,
.message-item.is-deleted-by-me {
  flex-direction: row;
  justify-content: center;
}

@keyframes messageSlideIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message-wrapper {
  max-width: 60%;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.message-item.is-own .message-wrapper {
  align-items: flex-end;
}

.message-header {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #999;
}

.message-item.is-own .message-header {
  flex-direction: row-reverse;
}

.sender-name {
  font-weight: 500;
  color: #666;
}

.message-time {
  font-size: 11px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  word-wrap: break-word;
  line-height: 1.5;
  font-size: 14px;
  background: #f0f0f0;
  color: #333;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
}

.message-item.is-own .message-bubble {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

/* ===== 消息状态行（撤回/删除） ===== */
.message-status-line {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 16px 0;
  animation: messageSlideIn 0.3s ease;
  position: relative;
}

.message-status-line::before,
.message-status-line::after {
  content: "";
  flex: 1;
  height: 1px;
  background: linear-gradient(to right, transparent, #bbb, transparent);
}

.message-status-line::before {
  margin-right: 12px;
}

.message-status-line::after {
  margin-left: 12px;
}

.status-text {
  font-size: 12px;
  color: #888;
  letter-spacing: 0.5px;
  white-space: nowrap;
}

.message-item.is-deleted .message-bubble {
  background-color: #f5f5f5;
  color: #999;
  font-style: italic;
}

.deleted-message {
  font-size: 13px;
}

.message-actions {
  display: flex;
  gap: 8px;
  margin-top: 4px;
  opacity: 0;
  transition: opacity 0.2s;
  font-size: 12px;
}

.message-item:hover .message-actions {
  opacity: 1;
}

.action-button {
  padding: 4px 8px;
  background: transparent;
  border: 1px solid #ddd;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  color: #666;
  transition: all 0.2s;
}

.action-button:hover:not(:disabled) {
  border-color: #667eea;
  color: #667eea;
  background-color: rgba(102, 126, 234, 0.05);
}

.action-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ===== 输入区域 ===== */
.input-area {
  padding: 16px 20px;
  background: white;
  border-top: 1px solid #e0e0e0;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.05);
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.message-input {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  max-height: 120px;
  transition: border-color 0.2s;
}

.message-input:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.send-button {
  padding: 12px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: opacity 0.2s;
  white-space: nowrap;
}

.send-button:hover:not(:disabled) {
  opacity: 0.9;
}

.send-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.input-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #999;
}

/* ===== 响应式设计 ===== */
@media (max-width: 768px) {
  .message-wrapper {
    max-width: 80%;
  }

  .message-input {
    min-height: 40px;
  }
}
</style>
