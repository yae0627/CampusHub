<script setup>
import { ref, computed, onMounted, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import PageHeader from "../components/PageHeader.vue";
import { Undo, Delete, AddPicture } from "@icon-park/vue-next";
import PageLayout from "../components/PageLayout.vue";
import { useAuth } from "../composables/useAuth";
import { useDialog } from "../composables/useDialog";
import { uploadImage } from "../services/imageApi";

const { toast, confirm } = useDialog();
import messageApi from "../services/messageApi";

// ===== 路由和用户认证 =====
const router = useRouter();
const route = useRoute();
const { isLoggedIn, userProfile } = useAuth();

// ===== 数据状态 =====
const PAGE_SIZE = 20;

const messages = ref([]);
const messageContent = ref("");
const loading = ref(false);
const error = ref(null);
const showMoreOptions = ref(false);
const messagesContainer = ref(null);
const conversationId = ref(null);
const participantName = ref("聊天");
const uploadingImage = ref(false);
const fileInput = ref(null);
const selectedImages = ref([]);
const previewImageUrl = ref(null);

async function handlePickImage() {
  fileInput.value?.click();
}

async function handleImageSelected(e) {
  const file = e.target.files?.[0];
  if (!file) return;
  try {
    uploadingImage.value = true;
    const base64 = await readAsBase64(file);
    const res = await uploadImage(file.name, file.type, file.size, base64);
    const data = res?.data;
    if (data?.imageId) {
      selectedImages.value.push({
        imageId: data.imageId,
        url: data.url,
        name: data.name || file.name,
      });
    }
  } catch (err) {
    toast("图片上传失败", "error");
  } finally {
    uploadingImage.value = false;
    e.target.value = "";
  }
}

function removeImage(index) {
  selectedImages.value.splice(index, 1);
}

function openImagePreview(url) {
  previewImageUrl.value = url;
}

function closeImagePreview() {
  previewImageUrl.value = null;
}

function readAsBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(reader.result.split(",")[1]);
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

const currentPage = ref(0);
const hasMore = ref(false);
const isLoadingMore = ref(false);

// ===== 计算属性 =====
const participantId = computed(() => route.params.participantId);
const currentUserId = computed(() => String(userProfile?.userId ?? ""));

// ===== 辅助函数 =====
function isOwnMessage(msg) {
  return String(msg.senderId) === currentUserId.value;
}

function isMessageRecalled(message) {
  return message.isRecalled === true;
}

function isMessageDeletedByMe(message) {
  if (!message.deletedByUserIds) return false;
  return message.deletedByUserIds.includes(Number(currentUserId.value));
}

function formatTime(dateStr) {
  if (!dateStr) return "";
  const date = new Date(dateStr);
  if (isNaN(date.getTime())) return "";
  const now = new Date();
  const diffMs = now - date;
  const diffMins = Math.floor(diffMs / 60000);
  const diffHours = Math.floor(diffMs / 3600000);
  const diffDays = Math.floor(diffMs / 86400000);

  if (diffMins < 1) return "刚刚";
  if (diffMins < 60) return `${diffMins}分钟前`;
  if (diffHours < 24) return `${diffHours}小时前`;
  if (diffDays < 7) return `${diffDays}天前`;

  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  const hours = String(date.getHours()).padStart(2, "0");
  const mins = String(date.getMinutes()).padStart(2, "0");
  return `${month}-${day} ${hours}:${mins}`;
}

function canRecallMessage(message) {
  // 检查是否在发送后2分钟内
  const now = new Date();
  const createdTime = new Date(message.sendTime);
  const diffMs = now - createdTime;
  const twoMinutesMs = 2 * 60 * 1000;
  return diffMs < twoMinutesMs;
}

async function fetchInitialMessages() {
  if (!isLoggedIn.value || !participantId.value) return;
  if (participantId.value === currentUserId.value) {
    error.value = "不能与自己聊天";
    loading.value = false;
    return;
  }

  try {
    loading.value = true;
    error.value = null;

    const convRes = await messageApi.getOrCreateConversation(participantId.value);
    const conv = convRes?.data;
    conversationId.value = conv.conversationId;
    participantName.value = conv.participantName || "聊天";

    // 加载第一页（最新 20 条，后端 DESC）
    const response = await messageApi.getConversationMessages(conv.conversationId, { pageNum: 1, pageSize: PAGE_SIZE });
    const items = response.data?.items || [];
    const total = response.data?.total || 0;

    // 反转数组：后端返回最新→最旧，反转为最旧→最新用于显示
    messages.value = [...items].reverse();
    currentPage.value = 1;
    hasMore.value = currentPage.value * PAGE_SIZE < total;


    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        setTimeout(() => {
          if (messagesContainer.value) {
            messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight;
          }
        }, 100);
      });
    });

    try {
      await messageApi.markConversationAsRead(conversationId.value);
    } catch (e) {
      console.warn("标记消息已读失败", e);
    }
  } catch (err) {
    error.value = err.message || "加载消息失败";
    console.error("Failed to fetch messages:", err);
  } finally {
    loading.value = false;
  }
}

async function loadMoreMessages() {
  if (isLoadingMore.value || !hasMore.value || !conversationId.value) return;

  try {
    isLoadingMore.value = true;
    const nextPage = currentPage.value + 1;
    const response = await messageApi.getConversationMessages(conversationId.value, { pageNum: nextPage, pageSize: PAGE_SIZE });
    const items = response.data?.items || [];
    const total = response.data?.total || 0;

    // 后端返回 DESC，反转为 ASC 后插入到数组头部
    const olderMessages = [...items].reverse();
    const prevHeight = messagesContainer.value?.scrollHeight || 0;
    messages.value = [...olderMessages, ...messages.value];
    currentPage.value = nextPage;
    hasMore.value = currentPage.value * PAGE_SIZE < total;

    // 保持滚动位置
    requestAnimationFrame(() => {
      if (messagesContainer.value) {
        messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight - prevHeight;
      }
    });
  } catch (err) {
    console.error("加载历史消息失败:", err);
  } finally {
    isLoadingMore.value = false;
  }
}

function onScroll() {
  const el = messagesContainer.value;
  if (!el) return;
  if (el.scrollTop <= 5 && hasMore.value) {
    loadMoreMessages();
  }
}

async function sendMessage() {
  const content = messageContent.value.trim();
  const hasImages = selectedImages.value.length > 0;
  if (!content && !hasImages) return;

  try {
    loading.value = true;
    error.value = null;
    const imageIds = selectedImages.value.map(img => img.imageId);
    const type = (!content && hasImages) ? "IMAGE" : "TEXT";
    await messageApi.sendMessage(participantId.value, content || "", type, imageIds);
    messageContent.value = "";
    selectedImages.value = [];
    const el = document.querySelector(".message-input");
    if (el) el.style.height = "";
    await fetchInitialMessages();
    scrollToBottom();
  } catch (err) {
    error.value = err.message || "发送消息失败";
    console.error("Failed to send message:", err);
  } finally {
    loading.value = false;
  }
}

async function handleDeleteMessage(message) {
  const ok = await confirm("确定要删除这条消息吗？", { title: "删除消息", danger: true });
  if (!ok) return;
  try {
    await messageApi.deleteMessage(message.messageId);
    await fetchInitialMessages();
  } catch (err) {
    error.value = err.message || "删除消息失败";
    console.error("Failed to delete message:", err);
  }
}

async function handleRecallMessage(message) {
  if (!canRecallMessage(message)) {
    toast("消息发送超过2分钟，无法撤回", "warning");
    return;
  }

  const ok2 = await confirm("确定要撤回这条消息吗？", { title: "撤回消息", danger: true });
  if (!ok2) return;
  try {
    await messageApi.recallMessage(message.messageId);
    await fetchInitialMessages();
  } catch (err) {
    error.value = err.message || "撤回消息失败";
    console.error("Failed to recall message:", err);
  }
}

async function handleClearChat() {
  const ok3 = await confirm("确定要清空与这个用户的所有对话吗？此操作不可撤销。", { title: "清空对话", danger: true });
  if (!ok3) return;
  try {
    messages.value = [];
    showMoreOptions.value = false;
  } catch (err) {
    error.value = err.message || "清空对话失败";
    console.error("Failed to clear chat:", err);
  }
}

function autoResize(e) {
  const el = e.target;
  el.style.height = "auto";
  el.style.height = Math.min(el.scrollHeight, 150) + "px";
}

function scrollToBottom() {
  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      setTimeout(() => {
        if (messagesContainer.value) {
          messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight;
        }
      }, 100);
    });
  });
}

function goBack() {
  router.push("/messages");
}

// ===== 生命周期 =====
onMounted(() => {
  fetchInitialMessages();
});

// 参与者改变时重新加载
watch(participantId, () => {
  fetchInitialMessages();
});
</script>

<template>
  <PageLayout to="/messages">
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

    <div v-if="error" class="error-state">
      <p>{{ error }}</p>
      <button @click="fetchInitialMessages" class="btn-retry">重新加载</button>
    </div>

    <div v-else-if="!isLoggedIn" class="not-logged-in">
      <p>请先登录</p>
      <router-link to="/auth" class="btn-primary">前往登录</router-link>
    </div>

    <div v-else class="chat-body">
      <div class="messages-area" ref="messagesContainer" @scroll="onScroll">
        <div v-if="messages.length === 0" class="empty-messages">
          <p>暂无消息，开始聊天吧</p>
        </div>
        <div
          v-for="message in messages"
          :key="message.messageId"
          class="message-item"
          :class="{
            'is-own': isOwnMessage(message),
            'is-recalled': isMessageRecalled(message),
            'is-deleted-by-me': isMessageDeletedByMe(message),
          }"
        >
          <div v-if="isMessageRecalled(message)" class="message-status-line">
            <span class="status-text">消息已撤回</span>
          </div>

          <div
            v-else-if="isMessageDeletedByMe(message)"
            class="message-status-line"
          >
            <span class="status-text">消息已删除</span>
          </div>

          <div v-else class="message-wrapper">
            <div class="message-header">
              <span class="sender-name">{{ message.senderName }}</span>
              <span class="message-time">{{ formatTime(message.sendTime) }}</span>
            </div>
            <div class="message-bubble">
              <span v-if="message.content" class="msg-text">{{ message.content }}</span>
              <div v-if="message.images && message.images.length > 0" class="msg-images-grid">
                <img
                  v-for="(img, idx) in message.images"
                  :key="idx"
                  :src="img.url"
                  :alt="img.name || '图片'"
                  class="msg-image"
                  @click.stop="openImagePreview(img.url)"
                />
              </div>
            </div>
            <div v-if="isOwnMessage(message)" class="message-actions">
              <button
                @click="handleRecallMessage(message)"
                :disabled="!canRecallMessage(message)"
                class="action-button"
              >
                <Undo size="12" /> 撤回
              </button>
              <button @click="handleDeleteMessage(message)" class="action-button">
                <Delete size="12" /> 删除
              </button>
            </div>
          </div>
        </div>
      </div>

      <div class="input-area">
        <div v-if="selectedImages.length > 0" class="image-preview-area">
          <div
            v-for="(img, idx) in selectedImages"
            :key="idx"
            class="image-preview-item"
          >
            <img :src="img.url" :alt="img.name" class="image-preview-thumb" @click="openImagePreview(img.url)" />
            <button class="image-preview-remove" @click="removeImage(idx)">&times;</button>
          </div>
        </div>
        <div class="input-wrapper">
          <button
            class="image-pick-btn"
            :disabled="uploadingImage"
            @click="handlePickImage"
            title="发送图片"
          >
            <AddPicture size="20" style="vertical-align: middle; transform: translateY(2.5px)" />
          </button>
          <input
            ref="fileInput"
            type="file"
            accept="image/*"
            hidden
            @change="handleImageSelected"
          />
          <textarea
            v-model="messageContent"
            @keydown.enter.ctrl="sendMessage"
            @input="autoResize"
            placeholder="输入消息... (Ctrl+Enter 发送)"
            class="message-input"
            rows="1"
          ></textarea>
          <button
            @click="sendMessage"
            :disabled="!messageContent.trim() && selectedImages.length === 0"
            class="send-button"
          >
            发送
          </button>
        </div>
      </div>
    </div>
    <Teleport to="body">
      <div v-if="previewImageUrl" class="image-overlay" @click.self="closeImagePreview">
        <button class="image-overlay-close" @click="closeImagePreview">&times;</button>
        <img :src="previewImageUrl" class="image-overlay-img" />
      </div>
    </Teleport>
  </PageLayout>
</template>

<style scoped>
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

/* ===== 聊天主体 ===== */
.chat-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "Microsoft YaHei", sans-serif;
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
  min-height: 0;
  overflow-y: auto;
  padding: 16px 20px 120px;
  display: flex;
  flex-direction: column;
  gap: 14px;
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
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 10px 16px;
  padding-bottom: max(10px, env(safe-area-inset-bottom));
  background: white;
  border-top: 1px solid #e0e0e0;
  z-index: 100;
}

.input-wrapper {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}

.message-input {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid #ddd;
  border-radius: 12px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  outline: none;
  line-height: 1.5;
  min-height: 40px;
  max-height: 150px;
}

.message-input:focus {
  border-color: #667eea;
  box-shadow: 0 0 0 2px rgba(102, 126, 234, 0.1);
}

.message-input:focus-visible {
  outline: none;
}

.send-button {
  flex-shrink: 0;
  padding: 8px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: opacity 0.2s;
}

.send-button:hover:not(:disabled) {
  opacity: 0.9;
}

.send-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.image-pick-btn {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border: 1px solid #ddd;
  border-radius: 20px;
  background: var(--bg-soft);
  cursor: pointer;
  display: grid;
  place-items: center;
  color: var(--color-text-soft);
  transition: all 0.2s;
}

.image-pick-btn:hover:not(:disabled) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.msg-text {
  white-space: pre-wrap;
}

.msg-images-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 4px;
}

.msg-image {
  max-width: 200px;
  max-height: 200px;
  border-radius: 8px;
  cursor: pointer;
  object-fit: contain;
  transition: opacity 0.2s;
}

.msg-image:hover {
  opacity: 0.85;
}

/* ===== 图片预览区（发送前） ===== */
.image-preview-area {
  display: flex;
  gap: 8px;
  padding: 8px 0;
  flex-wrap: wrap;
}

.image-preview-item {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e0e0e0;
}

.image-preview-thumb {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-preview-remove {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: none;
  background: rgba(0, 0, 0, 0.55);
  color: white;
  font-size: 12px;
  line-height: 18px;
  text-align: center;
  cursor: pointer;
  padding: 0;
}

/* ===== 全屏放大遮罩 ===== */
.image-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.85);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.image-overlay-img {
  max-width: 90vw;
  max-height: 90vh;
  object-fit: contain;
  border-radius: 8px;
}

.image-overlay-close {
  position: absolute;
  top: 16px;
  right: 20px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.2);
  color: white;
  font-size: 24px;
  cursor: pointer;
  display: grid;
  place-items: center;
}

.image-overlay-close:hover {
  background: rgba(255, 255, 255, 0.3);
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
