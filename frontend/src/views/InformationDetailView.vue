<!--
  InformationDetailView - 信息详情页
  功能说明：
    - 根据路由参数 ID 获取信息详情
    - 显示信息标题、作者、发布时间、详细内容等信息
    - 支持收藏/取消收藏功能
    - 支持点赞/取消点赞功能
    - 加载状态和错误状态处理
-->
<script setup>
import { ref, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ThumbsUp, Star, Caution } from "@icon-park/vue-next";
import PageLayout from "../components/PageLayout.vue";
import ImageGrid from "../components/ImageGrid.vue";
import CommentSection from "../components/CommentSection.vue";
import {
  getInformationDetail,
  deleteInformation,
} from "../services/contentApi";
import { getUserCredit } from "../services/creditApi";
import { getCurrentUser } from "../services/httpClient";
import { useContentActions } from "../composables/useContentActions";
import { useDialog } from "../composables/useDialog";

const { toast, confirm } = useDialog();

const route = useRoute();
const router = useRouter();
const { handleToggleFavorite, handleToggleLike, goToAuthorSpace } =
  useContentActions();

// ===== 信息详情数据 =====
const informationDetail = ref(null);
const authorCredit = ref(null);
const loading = ref(true);
const error = ref(null);

const reportReason = ref("");
const reportVisible = ref(false);
const showDeleteConfirmModal = ref(false);

const user = getCurrentUser();
const isAuthor = ref(false);

// 评论相关
const commentSectionRef = ref(null);
const commentText = ref("");

async function submitComment() {
  if (!commentText.value.trim()) return;
  try {
    await commentSectionRef.value.addComment(commentText.value);
    commentText.value = "";
  } catch {
    // error handled in CommentSection
  }
}

// ===== 生命周期 =====
onMounted(() => {
  fetchDetail();
});

// ===== 数据获取 =====
async function fetchDetail() {
  try {
    loading.value = true;
    error.value = null;
    const id = route.params.id;
    const response = await getInformationDetail(id);
    const data = response?.data || response;

    // 映射字段以适配 useContentActions
    data.id = data.contentId;
    data.type = "information";
    // 后端 InformationDetailResponse 现已包含 favorited 字段，直接使用
    data.favorite = data.favorited || false;
    data.likes = data.likeCount;

    informationDetail.value = data;

    // 获取作者信用信息
    if (data.authorId) {
      try {
        const creditRes = await getUserCredit(data.authorId);
        authorCredit.value = creditRes?.data || creditRes;
      } catch (cErr) {
        console.error("加载作者信用失败:", cErr);
      }
    }

    isAuthor.value = user && data?.authorId != null && String(user.userId) === String(data.authorId);
  } catch (err) {
    error.value = err.message || "加载失败";
    console.error("获取咨询详情失败:", err);
  } finally {
    loading.value = false;
  }
}

async function handleDeleteConfirm() {
  try {
    const id = route.params.id;
    await deleteInformation(id);
    router.push("/directory");
  } catch (err) {
    console.error("删除资讯失败:", err);
    toast("删除失败，请稍后重试", "error");
  }
}

function submitReport() {
  if (!reportReason.value.trim()) {
    return;
  }
  toast("举报已提交（调试）", "info");
  reportReason.value = "";
  reportVisible.value = false;
}
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <!-- 加载状态 -->
      <div v-if="loading" class="loading-state">
        <p>加载中...</p>
      </div>

      <!-- 错误状态 -->
      <div v-else-if="error" class="error-state">
        <p>{{ error }}</p>
        <button @click="fetchDetail" class="primary-button">重试</button>
      </div>

      <!-- 内容详情 -->
      <section v-else-if="informationDetail" class="glass-card">
        <h1 class="design-title">{{ informationDetail.title }}</h1>
        <p class="design-desc">
          作者：{{ informationDetail.authorName }} · 发布时间：{{
            informationDetail.createdDate
          }}
        </p>

        <div
          class="author-card clickable"
          @click="goToAuthorSpace(informationDetail.authorId)"
        >
          <div class="author-info">
            <div class="author-avatar">
              {{ (informationDetail.authorName || "?").slice(0, 1) }}
            </div>
            <div class="author-details">
              <h4>{{ informationDetail.authorName }}</h4>
              <p v-if="authorCredit">
                信用等级：{{ authorCredit.level }}
              </p>
              <p v-else>信用信息加载中...</p>
            </div>
          </div>
        </div>

        <article class="content-box">
          {{ informationDetail.description }}
        </article>

        <div
          v-if="informationDetail.images && informationDetail.images.length > 0"
          class="image-area"
        >
          <ImageGrid :images="informationDetail.images" />
        </div>

        <div class="action-row">
          <button
            :class="['chip', { 'chip--active': informationDetail.favorite }]"
            type="button"
            @click="handleToggleFavorite(informationDetail)"
          >
            <Star
              :theme="informationDetail.favorite ? 'filled' : 'outline'"
              size="16"
              fill="currentColor"
              style="vertical-align: middle; transform: translateY(2.5px)"
            />
            <span>{{
              informationDetail.favorite ? "已收藏" : "收藏"
            }}</span>
          </button>
          <button
            :class="['chip', { 'chip--active': informationDetail.liked }]"
            type="button"
            @click="handleToggleLike(informationDetail)"
          >
            <ThumbsUp theme="outline" size="16" style="vertical-align: middle; transform: translateY(2.5px)" />
            <span>{{ informationDetail.liked ? "已点赞" : "点赞" }}</span>
            <span class="count-badge">{{ informationDetail.likes }}</span>
          </button>
          <button
            :class="['chip', { 'chip--active': reportVisible }]"
            type="button"
            @click="reportVisible = !reportVisible"
          >
            <Caution
              theme="outline"
              size="16"
              style="vertical-align: middle; transform: translateY(2.5px)"
            />
            <span>举报</span>
          </button>

          <div class="spacer"></div>

          <button
            v-if="isAuthor"
            class="danger-button delete-btn-large"
            type="button"
            @click="showDeleteConfirmModal = true"
          >
            删除资讯
          </button>
        </div>

        <div v-if="reportVisible" class="report-box">
          <textarea
            v-model="reportReason"
            class="textarea-line"
            placeholder="请输入举报理由"
          ></textarea>
          <div class="report-actions-row">
            <button
              class="secondary-button"
              type="button"
              @click="reportVisible = false"
            >
              取消
            </button>
            <button class="danger-button" type="button" @click="submitReport">
              发送举报
            </button>
          </div>
        </div>

        <CommentSection
          ref="commentSectionRef"
          :target-id="informationDetail.contentId"
          target-type="information"
          @comment-added="informationDetail.commentCount++"
        />
      </section>
    </section>

    <!-- 评论输入固定底栏 -->
    <div class="comment-bar">
      <div v-if="commentSectionRef?.replyingTo" class="comment-bar__reply-hint">
        回复 <strong>{{ commentSectionRef.replyingTo.authorName }}</strong>
        <button class="comment-bar__cancel-reply" @click="commentSectionRef.cancelReply()">取消</button>
      </div>
      <div class="comment-bar__row">
        <input
          v-model="commentText"
          class="comment-bar__input"
          type="text"
          :placeholder="commentSectionRef?.replyingTo ? '回复内容...' : '写下你的评论'"
          @keyup.enter="submitComment"
        />
        <button class="primary-button" type="button" @click="submitComment">发送</button>
      </div>
    </div>

    <!-- 删除确认弹窗 -->
    <div
      v-if="showDeleteConfirmModal"
      class="modal-overlay"
      @click.self="showDeleteConfirmModal = false"
    >
      <div class="modal-content glass-card mini-modal">
        <div class="modal-header">
          <h3 class="modal-title">确认删除资讯</h3>
          <button class="close-btn" @click="showDeleteConfirmModal = false">
            ×
          </button>
        </div>
        <div class="modal-body">
          <p>您确定要删除该资讯吗？</p>
          <p class="modal-tip">删除后内容不可恢复。</p>
        </div>
        <div class="modal-footer">
          <button
            class="secondary-button"
            @click="showDeleteConfirmModal = false"
          >
            暂不删除
          </button>
          <button class="danger-button" @click="handleDeleteConfirm">
            确认删除
          </button>
        </div>
      </div>
    </div>
  </PageLayout>
</template>

<style scoped>
/* 页面特定样式 */
.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  gap: 16px;
}

.content-box {
  margin-top: 12px;
  padding: 12px;
  line-height: 1.6;
  color: var(--color-heading);
}

.image-area {
  margin-top: 12px;
}

.author-card {
  margin-top: 16px;
  padding: 12px;
  background: var(--bg-soft);
  border-radius: 12px;
  border: 1px solid var(--line-default);
  transition: all 0.2s ease;
}

.author-card.clickable {
  cursor: pointer;
}

.author-card.clickable:hover {
  background: var(--bg-card);
  transform: translateY(-2px);
  border-color: var(--color-primary-soft);
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.action-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid var(--line-default);
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.chip:hover {
  transform: translateY(-1px);
  border-color: var(--color-primary);
}

.chip--active {
  background: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

.spacer {
  flex: 1;
}

.danger-button {
  padding: 10px 24px;
  border-radius: 12px;
  background: #ff4d4f;
  color: white;
  font-weight: 600;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.2);
}

.danger-button:hover {
  background: #ff7875;
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(255, 77, 79, 0.3);
}

.mini-modal {
  max-width: 400px;
}

.modal-body {
  padding: 20px 0;
  text-align: center;
}

.modal-tip {
  font-size: 0.85rem;
  color: var(--color-text-light);
  margin-top: 8px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid var(--line-default);
}

.author-details {
  display: grid;
  gap: 2px;
}

.author-details h4 {
  margin: 0;
  font-size: 0.95rem;
  font-weight: 700;
  color: var(--color-heading);
}

.author-details p {
  margin: 0;
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.action-row {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.report-box {
  margin-top: 12px;
  display: grid;
  gap: 8px;
  padding: 12px;
  background: rgba(220, 53, 69, 0.05);
  border-radius: 12px;
  border: 1px solid rgba(220, 53, 69, 0.1);
}

.report-actions-row {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.comment-box {
  margin-top: 12px;
}

.send-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
  margin-top: 8px;
}

/* 评论样式增强 */
.comment-item {
  list-style: none;
  padding: 16px 0;
  border-bottom: 1px solid var(--line-default);
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-main {
  position: relative;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.comment-author {
  color: var(--color-primary);
  font-weight: 700;
  font-size: 0.95rem;
}

.comment-date {
  font-size: 0.75rem;
  color: var(--color-text-soft);
}

.comment-content {
  font-size: 0.95rem;
  line-height: 1.5;
  color: var(--color-text);
  white-space: pre-wrap;
  margin-bottom: 8px;
}

.comment-actions {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
}

.action-btn {
  background: none;
  border: none;
  font-size: 0.85rem;
  color: var(--color-text-soft);
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: color 0.2s;
  padding: 4px 8px;
  border-radius: 4px;
}

.action-btn:hover {
  color: var(--color-primary);
  background: var(--color-primary-soft);
}

.action-btn--active {
  color: var(--color-primary);
  font-weight: 700;
}

.action-btn--active span {
  transform: scale(1.2);
  display: inline-block;
}

/* 二级评论区 */
.replies-area {
  margin-top: 12px;
  margin-left: 32px;
  padding: 12px;
  background: rgba(var(--color-primary-rgb), 0.03);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.reply-item {
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line-default);
}

.reply-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.reply-at {
  color: var(--color-primary);
  font-weight: 600;
  margin-right: 4px;
}

/* 回复提示 */
.reply-indicator {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  padding: 8px 12px;
  border-radius: 8px;
  margin-bottom: 8px;
  font-size: 0.9rem;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.cancel-reply {
  background: none;
  border: none;
  color: var(--error);
  cursor: pointer;
  font-weight: 600;
}

.empty-comments {
  text-align: center;
  color: var(--color-text-soft);
  padding: 24px 0;
  font-style: italic;
}

.side-title {
  font-size: 1.1rem;
  font-weight: 700;
  margin-bottom: 16px;
  color: var(--color-primary);
}

.back-button {
  position: absolute;
  top: 18px;
  right: 18px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 16px;
  border: 1px solid var(--line-default);
  border-radius: 999px;
  background: var(--bg-card);
  color: var(--color-text);
  font-size: 0.88rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}

.back-button:hover {
  border-color: var(--color-primary);
  color: var(--color-primary-hover);
  background: var(--color-primary-soft);
  box-shadow: var(--focus-ring);
}

@media (max-width: 768px) {
  .send-row {
    grid-template-columns: 1fr;
  }

  .primary-button,
  .secondary-button {
    width: 100%;
  }
}
.danger-chip {
  color: var(--error);
  border-color: var(--error);
}

.danger-chip:hover {
  background: rgba(220, 53, 69, 0.1);
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);
  backdrop-filter: blur(4px);
  display: grid;
  place-items: center;
  z-index: 1000;
}

.mini-modal {
  max-width: 400px;
  width: 90%;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 1.5rem;
  cursor: pointer;
}

.modal-body {
  padding: 20px 0;
  text-align: center;
}

.modal-tip {
  font-size: 0.85rem;
  color: var(--color-text-light);
  margin-top: 8px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid var(--line-default);
}

.danger-button {
  padding: 10px 20px;
  border-radius: 12px;
  background: var(--error);
  color: white;
  font-weight: 600;
  border: none;
  cursor: pointer;
  transition: all 0.2s;
}

/* 之前已存在此样式，确保合并 */
.danger-button:hover {
  filter: brightness(1.1);
  transform: translateY(-1px);
}

/* 评论固定底栏 */
.comment-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: var(--bg-card);
  border-top: 1px solid var(--line-default);
  padding: 12px 24px;
  padding-bottom: max(12px, env(safe-area-inset-bottom));
  box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.08);
}

.comment-bar__reply-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  margin-bottom: 8px;
  background: var(--color-primary-soft);
  border-radius: 8px;
  font-size: 0.85rem;
  color: var(--color-primary-hover);
}

.comment-bar__cancel-reply {
  margin-left: auto;
  background: none;
  border: none;
  color: var(--error);
  cursor: pointer;
  font-weight: 600;
  font-size: 0.8rem;
}

.comment-bar__row {
  display: flex;
  gap: 12px;
  align-items: center;
  max-width: 1180px;
  margin: 0 auto;
}

.comment-bar__input {
  flex: 1;
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid var(--line-strong);
  border-radius: 14px;
  font-size: 0.95rem;
  color: var(--color-heading);
  background: var(--color-background-soft);
  outline: none;
  transition: border-color 0.2s ease;
}

.comment-bar__input:focus {
  border-color: var(--color-primary);
  box-shadow: var(--focus-ring);
}
</style>
