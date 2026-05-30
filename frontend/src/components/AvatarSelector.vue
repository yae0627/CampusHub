<!--
  AvatarSelector - 头像选择和查看组件
  功能：
  - 显示当前头像（或首字母默认头像）
  - 点击查看大图
  - 选择图片文件并上传
  - 调用独立的头像更新接口
-->

<script setup>
import { computed, ref } from "vue";
import { uploadImage } from "../services/imageApi";
import { updateCurrentUserAvatar } from "../services/userApi";

const props = defineProps({
  nickname: String,
  avatarUrl: String,
  userId: [String, Number],
});

const emit = defineEmits(["avatar-updated"]);

const avatarInputRef = ref(null);
const isLoading = ref(false);
const showPreview = ref(false);
const feedback = ref({ type: "", message: "" });

// 计算首字母用于默认头像
const avatarLetter = computed(() =>
  (props.nickname?.trim()?.slice(0, 1) || "U").toUpperCase()
);

function showFeedback(type, message) {
  feedback.value = { type, message };
  setTimeout(() => {
    feedback.value = { type: "", message: "" };
  }, 3000);
}

function triggerAvatarInput() {
  avatarInputRef.value?.click();
}

function handleAvatarPreview() {
  showPreview.value = true;
}

function closePreview() {
  showPreview.value = false;
}

async function handleAvatarInput(event) {
  const file = event.target.files?.[0];
  if (!file) return;

  // 验证文件类型
  if (!file.type.startsWith("image/")) {
    showFeedback("error", "请选择图片文件");
    return;
  }

  // 验证文件大小（最大 5MB）
  const maxSize = 5 * 1024 * 1024;
  if (file.size > maxSize) {
    showFeedback("error", "图片文件过大，请选择小于 5MB 的文件");
    return;
  }

  isLoading.value = true;

  try {
    // 1. 读取文件为 Base64
    const base64Content = await readFileAsBase64(file);

    // 2. 上传图片获取 imageId
    const uploadResult = await uploadImage(
      file.name,
      file.type,
      file.size,
      base64Content
    );

    const imageId = uploadResult?.data?.imageId;
    if (!imageId) {
      throw new Error("服务器未返回图片ID");
    }

    // 3. 使用 imageId 更新用户头像
    const avatarResult = await updateCurrentUserAvatar(imageId, props.userId);

    if (avatarResult?.data?.avatarUrl) {
      showFeedback("success", "头像更新成功");
      emit("avatar-updated", avatarResult.data.avatarUrl);
      // 重置输入框
      event.target.value = "";
    }
  } catch (err) {
    console.error("头像更新失败:", err);
    showFeedback("error", err.message || "头像更新失败，请重试");
  } finally {
    isLoading.value = false;
  }
}

function readFileAsBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      // 移除 "data:image/...;base64," 前缀，只保留 base64 内容
      const base64 =
        typeof reader.result === "string"
          ? reader.result.split(",")[1]
          : "";
      resolve(base64);
    };
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}
</script>

<template>
  <div class="avatar-selector">
    <!-- 头像显示和操作 -->
    <div class="avatar-container">
      <!-- 头像 -->
      <div class="avatar-display" @click="handleAvatarPreview">
        <img
          v-if="avatarUrl && avatarUrl.trim()"
          :src="avatarUrl"
          :alt="nickname"
          class="avatar-image"
        />
        <div v-else class="avatar-placeholder">
          {{ avatarLetter }}
        </div>
        <!-- 悬停提示 -->
        <div class="avatar-hover-hint">点击查看 / 更换头像</div>
      </div>

      <!-- 操作按钮 -->
      <div class="avatar-actions">
        <button
          @click="triggerAvatarInput"
          :disabled="isLoading"
          class="btn-change-avatar"
        >
          {{ isLoading ? "上传中..." : "更换头像" }}
        </button>
      </div>

      <!-- 隐藏的文件输入 -->
      <input
        ref="avatarInputRef"
        type="file"
        accept="image/*"
        @change="handleAvatarInput"
        style="display: none"
      />
    </div>

    <!-- 反馈信息 -->
    <div v-if="feedback.message" :class="`feedback feedback-${feedback.type}`">
      {{ feedback.message }}
    </div>

    <!-- 头像预览模态框 -->
    <div v-if="showPreview" class="avatar-preview-modal" @click="closePreview">
      <div class="preview-content" @click.stop>
        <button class="btn-close" @click="closePreview">×</button>
        <img
          v-if="avatarUrl && avatarUrl.trim()"
          :src="avatarUrl"
          :alt="nickname"
          class="preview-image"
        />
        <div v-else class="preview-placeholder">
          {{ avatarLetter }}
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.avatar-selector {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.avatar-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
}

.avatar-display {
  position: relative;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid #ddd;
  transition: border-color 0.3s ease;
}

.avatar-display:hover {
  border-color: #333;
}

.avatar-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-size: 48px;
  font-weight: bold;
}

.avatar-hover-hint {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  text-align: center;
  padding: 4px;
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.avatar-display:hover .avatar-hover-hint {
  opacity: 1;
}

.avatar-actions {
  display: flex;
  gap: 0.5rem;
}

.btn-change-avatar {
  padding: 0.5rem 1.5rem;
  background: #333;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s ease;
}

.btn-change-avatar:hover:not(:disabled) {
  background: #555;
}

.btn-change-avatar:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.feedback {
  padding: 0.75rem 1rem;
  border-radius: 4px;
  font-size: 14px;
  text-align: center;
  animation: slideDown 0.3s ease;
}

.feedback-success {
  background: #d4edda;
  color: #155724;
  border: 1px solid #c3e6cb;
}

.feedback-error {
  background: #f8d7da;
  color: #721c24;
  border: 1px solid #f5c6cb;
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 预览模态框 */
.avatar-preview-modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.preview-content {
  position: relative;
  background: white;
  border-radius: 8px;
  overflow: hidden;
  max-width: 90vw;
  max-height: 90vh;
}

.preview-image {
  width: 100%;
  height: auto;
  display: block;
}

.preview-placeholder {
  width: 400px;
  height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-size: 120px;
  font-weight: bold;
}

.btn-close {
  position: absolute;
  top: 10px;
  right: 10px;
  background: rgba(0, 0, 0, 0.5);
  color: white;
  border: none;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  font-size: 28px;
  cursor: pointer;
  transition: background 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.btn-close:hover {
  background: rgba(0, 0, 0, 0.8);
}
</style>
