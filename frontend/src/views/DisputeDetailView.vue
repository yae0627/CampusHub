<script setup>
import { computed, onMounted, watch, ref } from "vue";
import { useRouter } from "vue-router";
import PageLayout from "../components/PageLayout.vue";
import { useDisputeDetail } from "../composables/useDisputeDetail";
import ImageGrid from "../components/ImageGrid.vue";
import CommentSection from "../components/CommentSection.vue";
import { getCurrentUser } from "../services/httpClient";

const router = useRouter();
const {
  dispute,
  loading,
  error,
  canVote,
  voteReason,
  hasVoted,
  userVoteChoice,
  voteLoading,
  revokeLoading,
  castVote,
  revokeVote,
  isComplainant,
  reconcileLoading,
  withdrawLoading,
  reconcileDispute,
  withdrawDispute,
  feedback,
  clearFeedback,
} = useDisputeDetail();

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

const user = getCurrentUser();

// 自动清除反馈消息
watch(
  () => feedback.text,
  (newVal) => {
    if (newVal) {
      setTimeout(() => clearFeedback(), 3000);
    }
  },
);

// 计算票数占比
const supportRatio = computed(() => {
  if (!dispute.value) return 50;
  const total = dispute.value.supportCount + dispute.value.opposeCount;
  if (total === 0) return 50;
  return (dispute.value.supportCount / total) * 100;
});

const statusMap = {
  OPEN: "投票中",
  RESOLVED: "投票结束",
  PROCESSING: "处理中",
  REJECTED: "已驳回",
};

const goToUser = (uid) => router.push(`/personal-space/${uid}`);
const goToDemand = (did) => router.push(`/demand/${did}`);
</script>

<template>
  <PageLayout to="/disputes">
    <div v-if="loading" class="state-container">加载中...</div>
    <div v-else-if="error" class="state-container error">{{ error }}</div>

    <div v-else-if="dispute" class="view-container">

      <!-- 1. 顶部投票进度条 -->
      <section class="vote-summary glass-card">
        <div class="summary-meta">
          <span class="status-indicator">{{ statusMap[dispute.status] }}</span>
          <div class="score-display">
            <span class="score support">{{ dispute.supportCount }}</span>
            <span class="vs">对</span>
            <span class="score oppose">{{ dispute.opposeCount }}</span>
          </div>
        </div>
        <div class="progress-wrapper">
          <div class="progress-track">
            <div
              class="progress-fill support"
              :style="{ width: supportRatio + '%' }"
            ></div>
            <div
              class="progress-fill oppose"
              :style="{ width: 100 - supportRatio + '%' }"
            ></div>
          </div>
          <div class="progress-labels">
            <span>支持投诉方</span>
            <span>支持被投诉方</span>
          </div>
        </div>
      </section>

      <hr class="section-divider" />

      <!-- 2. 基本信息区 -->
      <section class="info-section glass-card">
        <div class="parties-comparison">
          <div class="user-block" @click="goToUser(dispute.complainantId)">
            <span class="round-avatar">{{
              dispute.complainantName?.slice(0, 1) || "?"
            }}</span>
            <div class="name-tag">
              <span class="nickname">{{ dispute.complainantName }}</span>
              <span class="role">投诉方</span>
            </div>
          </div>
          <div class="vs-circle">VS</div>
          <div class="user-block" @click="goToUser(dispute.respondentId)">
            <span class="round-avatar">{{
              dispute.respondentName?.slice(0, 1) || "?"
            }}</span>
            <div class="name-tag">
              <span class="nickname">{{ dispute.respondentName }}</span>
              <span class="role">被投诉方</span>
            </div>
          </div>
        </div>
        <div class="linked-demand">
          <span class="label">关联需求:</span>
          <h2 class="title-link" @click="goToDemand(dispute.demandId)">
            {{ dispute.demandTitle || "未知需求" }}
          </h2>
        </div>
      </section>

      <hr class="section-divider" />

      <!-- 3. 申诉内容区 -->
      <section class="content-section glass-card">
        <h3 class="section-title">申诉理由</h3>
        <p class="reason-text">{{ dispute.reason }}</p>
        <div
          v-if="dispute.images && dispute.images.length > 0"
          class="image-area"
        >
          <ImageGrid :images="dispute.images" />
        </div>
      </section>

      <hr class="section-divider" />

      <!-- 反馈消息 -->
      <div
        v-if="feedback.text"
        :class="['feedback', `feedback--${feedback.type}`]"
      >
        {{ feedback.text }}
      </div>

      <!-- 4. 投票操作区 -->
      <section class="action-section glass-card">
        <!-- 未投票状态 -->
        <template v-if="!hasVoted">
          <div v-if="!canVote" class="no-permission">
            {{ voteReason || "暂无法投票" }}
          </div>
          <div v-else class="vote-buttons">
            <button
              class="vote-btn support"
              :disabled="voteLoading"
              @click="castVote('SUPPORT')"
            >
              支持投诉方
            </button>
            <button
              class="vote-btn oppose"
              :disabled="voteLoading"
              @click="castVote('OPPOSE')"
            >
              支持被投诉方
            </button>
          </div>
        </template>

        <!-- 已投票状态 -->
        <template v-else>
          <div class="voted-section">
            <div class="voted-info">
              <div class="vote-choice">
                您已投票：
                <span
                  :class="[
                    'choice-badge',
                    userVoteChoice === 'SUPPORT' ? 'support' : 'oppose',
                  ]"
                >
                  {{
                    userVoteChoice === "SUPPORT" ? "支持投诉方" : "支持被投诉方"
                  }}
                </span>
              </div>
              <p class="voted-tips">如投票有误，可撤回重新投票</p>
            </div>
            <button
              class="revoke-btn"
              :disabled="revokeLoading"
              @click="revokeVote"
            >
              {{ revokeLoading ? "撤销中..." : "撤回投票" }}
            </button>
          </div>
        </template>
      </section>

      <!-- 投诉方操作：和解 / 撤回 -->
      <section
        v-if="isComplainant && dispute.status === 'OPEN'"
        class="action-section glass-card"
      >
        <h3 class="section-title">投诉方操作</h3>
        <div class="complainant-actions">
          <button
            class="vote-btn support"
            :disabled="reconcileLoading"
            @click="reconcileDispute"
          >
            {{ reconcileLoading ? "处理中..." : "和解" }}
          </button>
          <button
            class="secondary-button"
            :disabled="withdrawLoading"
            @click="withdrawDispute"
          >
            {{ withdrawLoading ? "处理中..." : "撤回纠纷" }}
          </button>
        </div>
      </section>

      <hr class="section-divider" />

      <!-- 5. 评论区 -->
      <section class="comment-section glass-card">
        <CommentSection
          ref="commentSectionRef"
          :targetId="dispute.disputeId"
          targetType="dispute"
        />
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
    </div>
  </PageLayout>
</template>

<style scoped>
.dispute-detail-page {
  min-height: 100vh;
  padding: 40px 20px;
  background:
    radial-gradient(
      circle at top right,
      var(--surface-glow-top),
      transparent 40%
    ),
    linear-gradient(
      160deg,
      var(--surface-gradient-start) 0%,
      var(--surface-gradient-end) 100%
    );
}

.view-container {
  max-width: 960px;
  margin: 0 auto;
  width: 100%;
  padding: 0 16px 80px;
}

.back-link {
  background: none;
  border: none;
  color: var(--color-primary);
  font-weight: 600;
  cursor: pointer;
  margin-bottom: 20px;
}

.glass-card {
  background: var(--surface-card-translucent);
  border: 1px solid var(--color-border);
  border-radius: 24px;
  padding: 32px;
  backdrop-filter: blur(12px);
}

.section-divider {
  border: none;
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent,
    var(--color-border),
    transparent
  );
  margin: 24px 0;
}

/* 投票进度条样式 */
.vote-summary {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.summary-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.status-indicator {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  padding: 6px 16px;
  border-radius: 20px;
  font-weight: 700;
}

.score-display {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 1.8rem;
  font-weight: 800;
}

.score.support {
  color: var(--color-primary);
}
.score.oppose {
  color: #f24e4e;
}
.vs {
  font-size: 1rem;
  color: var(--color-text-dim);
}

.progress-track {
  height: 12px;
  display: flex;
  border-radius: 6px;
  overflow: hidden;
  background: #eee;
}

.progress-fill.support {
  background: var(--color-primary);
}
.progress-fill.oppose {
  background: #f24e4e;
}

.progress-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-text);
}

/* 基本信息区 */
.parties-comparison {
  display: flex;
  justify-content: space-around;
  align-items: center;
  margin-bottom: 24px;
}

.user-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.round-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border: 3px solid white;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  display: grid;
  place-items: center;
  font-size: 2rem;
  font-weight: 700;
}

.name-tag {
  display: flex;
  flex-direction: column;
  text-align: center;
}

.role {
  font-size: 0.8rem;
  color: var(--color-text-dim);
}

.vs-circle {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: var(--color-border);
  display: flex;
  align-items: center;
  justify-content: center;
  font-style: italic;
  font-weight: 900;
  color: var(--color-text-dim);
}

.title-link {
  color: var(--color-heading);
  font-size: 1.4rem;
  cursor: pointer;
}

.title-link:hover {
  color: var(--color-primary);
  text-decoration: underline;
}

/* 申诉内容 */
.reason-text {
  line-height: 1.8;
  color: var(--color-heading);
  white-space: pre-wrap;
  margin-bottom: 20px;
}

.section-title {
  font-size: 1.2rem;
  font-weight: 800;
  margin-bottom: 16px;
  color: var(--color-heading);
}

/* 投票操作 */
.action-section {
  text-align: center;
}

.vote-buttons {
  display: flex;
  justify-content: center;
  gap: 24px;
}

.vote-btn {
  padding: 14px 28px;
  border-radius: 14px;
  border: none;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.3s ease;
}

.vote-btn.support {
  background: var(--color-primary);
  color: white;
}

.vote-btn.oppose {
  background: #f24e4e;
  color: white;
}

.vote-btn:hover:not(:disabled) {
  transform: scale(1.05);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.voted-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 16px;
  background: var(--surface-secondary);
  border-radius: 12px;
}

.voted-info {
  flex: 1;
  text-align: left;
}

.vote-choice {
  font-weight: 600;
  color: var(--color-text);
  margin-bottom: 6px;
}

.choice-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 0.85rem;
  font-weight: 700;
  margin-left: 8px;
}

.choice-badge.support {
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
}

.choice-badge.oppose {
  background: rgba(242, 78, 78, 0.1);
  color: #f24e4e;
}

.voted-tips {
  margin: 0;
  font-size: 0.85rem;
  color: var(--color-text-dim);
}

.revoke-btn {
  padding: 10px 20px;
  border-radius: 10px;
  border: 2px solid var(--color-primary);
  background: transparent;
  color: var(--color-primary);
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
}

.revoke-btn:hover:not(:disabled) {
  background: var(--color-primary-soft);
  transform: translateY(-2px);
}

.revoke-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.feedback {
  margin: 0 0 14px;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 14px;
}

.feedback--success {
  background: var(--success-soft);
  border: 1px solid var(--success-border);
  color: var(--success-text);
}

.feedback--error {
  background: var(--error-soft);
  border: 1px solid var(--error-border);
  color: var(--error-text);
}

.complainant-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
}

.no-permission,
.voted-msg {
  color: var(--color-text-dim);
  font-weight: 600;
}

/* 评论底栏 */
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
