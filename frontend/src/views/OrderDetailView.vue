<!--
  OrderDetailView - 订单详情页
  功能说明：
  - 根据路由参数 ID 获取订单详情
  - 显示订单编号、状态、创建时间、完成时间等信息
  - 支持取消订单、完成订单操作
  - 支持提交评价
  - 加载状态和错误状态处理
-->

<script setup>
import { ref, computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import PageLayout from "../components/PageLayout.vue";
import { useOrderOperations } from "../composables/useOrderOperations";
import { useDialog } from "../composables/useDialog";
import { getCurrentUser } from "../services/httpClient";
import { Comment, BalanceTwo } from "@icon-park/vue-next";

const { toast, confirm } = useDialog();

const router = useRouter();
const route = useRoute();
const currentUserId = computed(() => getCurrentUser()?.userId);
const {
  orderDetail,
  orderReviews,
  existingDispute,
  loading,
  error,
  submitLocked,
  status,
  statusClass,
  isOrderParty,
  canAccessOrder,
  accessDenialReason,
  fetchOrderDetail,
  applyCancel: applyCancelAction,
  completeOrderAction,
  submitReview: submitReviewAction,
  createDisputeAction,
  revokeCompleteAction,
  revokeCancelAction,
  updateReviewAction,
  deleteReviewAction,
} = useOrderOperations();

const showDisputeForm = ref(false);
const disputeReason = ref("");

// 评价编辑
const editingReviewId = ref(null);
const editReviewScore = ref(5);
const editReviewContent = ref("");

function contactUser(userId) {
  router.push(`/messages/${userId}`);
}

// ===== 用户交互状态 (UI 专用) =====
const score = ref(5);
const reviewContent = ref("");

const hasRated = computed(() => {
  if (!orderReviews.value || !currentUserId.value) return false;
  return orderReviews.value.some((r) => String(r.fromUserId) === String(currentUserId.value));
});

// ===== 生命周期 =====
onMounted(() => {
  fetchOrderDetail(route.params.id);
});

// ===== 订单操作封装 (带确认框) =====
async function handleCancel() {
  const ok = await confirm("你确定要申请取消订单吗？", { title: "取消订单", danger: true });
  if (!ok) return;
  try {
    await applyCancelAction();
  } catch (err) {
    toast("操作失败：" + err.message, "error");
  }
}

async function handleComplete() {
  const ok2 = await confirm("你确定要完成订单吗？", { title: "确认完成" });
  if (!ok2) return;
  try {
    await completeOrderAction();
  } catch (err) {
    toast("操作失败：" + err.message, "error");
  }
}

const canDispute = computed(() => {
  if (!isOrderParty.value || !orderDetail.value) return false;
  if (existingDispute.value) return false;
  const s = orderDetail.value.status;
  return s !== "IN_DISPUTE";
});

async function handleCreateDispute() {
  if (!disputeReason.value.trim()) return;
  const ok = await confirm("确定要对该订单发起纠纷吗？纠纷发起后将由管理员介入处理。", { title: "发起纠纷", danger: true });
  if (!ok) return;
  try {
    await createDisputeAction(disputeReason.value);
    disputeReason.value = "";
    showDisputeForm.value = false;
    toast("纠纷已发起，请等待管理员处理", "success");
  } catch (err) {
    toast("发起纠纷失败：" + err.message, "error");
  }
}

async function handleRevokeComplete() {
  const ok = await confirm("确定要撤销完成确认吗？", { title: "撤销确认完成" });
  if (!ok) return;
  try {
    await revokeCompleteAction();
    toast("已撤销完成确认", "success");
  } catch (err) {
    toast("撤销失败：" + err.message, "error");
  }
}

async function handleRevokeCancel() {
  const ok = await confirm("确定要撤销取消申请吗？", { title: "撤销取消申请" });
  if (!ok) return;
  try {
    await revokeCancelAction();
    toast("已撤销取消申请", "success");
  } catch (err) {
    toast("撤销失败：" + err.message, "error");
  }
}

function startEditReview(review) {
  editingReviewId.value = review.reviewId;
  editReviewScore.value = review.score || 5;
  editReviewContent.value = review.content || "";
}

function cancelEditReview() {
  editingReviewId.value = null;
}

async function handleUpdateReview() {
  if (!editReviewContent.value.trim()) return;
  try {
    await updateReviewAction(editingReviewId.value, {
      score: Number(editReviewScore.value) || 5,
      content: editReviewContent.value.trim(),
    });
    editingReviewId.value = null;
    toast("评价已更新", "success");
  } catch (err) {
    toast("更新失败：" + err.message, "error");
  }
}

async function handleDeleteReview(reviewId) {
  const ok = await confirm("确定要删除评价吗？", { title: "删除评价", danger: true });
  if (!ok) return;
  try {
    await deleteReviewAction(reviewId);
    toast("评价已删除", "success");
  } catch (err) {
    toast("删除失败：" + err.message, "error");
  }
}

async function handleSubmitReview() {
  if (!reviewContent.value.trim()) return;

  let finalScore = Number(score.value);
  if (isNaN(finalScore)) finalScore = 5.0;
  finalScore = Math.max(0, Math.min(5, finalScore));
  finalScore = Math.round(finalScore * 10) / 10;

  try {
    await submitReviewAction({
      score: finalScore,
      content: reviewContent.value.trim(),
    });
    reviewContent.value = "";
  } catch (err) {
    toast("提交评价失败：" + err.message, "error");
  }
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
        <button @click="fetchOrderDetail" class="primary-button">重试</button>
      </div>

      <!-- 权限不足 -->
      <div
        v-else-if="orderDetail && !canAccessOrder"
        class="access-denied-state"
      >
        <div class="denied-icon">🔒</div>
        <h2>无权访问</h2>
        <p class="denied-reason">{{ accessDenialReason }}</p>
        <p class="denied-tip">
          只有在订单进入纠纷流程后，其他用户才能查看订单详情以参与仲裁
        </p>
        <button @click="$router.back()" class="primary-button">返回</button>
      </div>

      <!-- 订单详情 -->
      <section
        v-else-if="orderDetail && canAccessOrder"
        class="order-detail-container"
      >
        <!-- 顶部状态横幅 -->
        <header :class="['status-banner', statusClass]">
          <div class="status-icon">
            <span v-if="status === '进行中'">⚡</span>
            <span v-else-if="status === '待评价'">⏳</span>
            <span v-else-if="status === '已完成'">✅</span>
            <span v-else-if="status === '已取消'">❌</span>
            <span v-else-if="status === '纠纷中' || status === '发起纠纷'">❌</span>
          </div>
          <div class="status-info">
            <h2 class="status-text">{{ status }}</h2>
            <p v-if="status === '进行中'" class="status-tip">
              订单正在进行中，请按时完成任务
            </p>
            <p v-else-if="status === '待评价'" class="status-tip">
              任务已提交，请对本次合作进行评价
            </p>
            <p v-else-if="status === '已完成'" class="status-tip">
              订单已圆满结束，期待下次合作
            </p>
            <p v-else-if="status === '已取消'" class="status-tip">
              该订单由于某些原因已被取消
            </p>
            <p v-else-if="status === '纠纷中' || status === '发起纠纷'" class="status-tip">
              该订单已进入纠纷处理流程，等待仲裁处理
            </p>
          </div>
        </header>

        <div class="detail-grid">
          <!-- 左侧：主要信息 -->
          <div class="grid-main">
            <div class="glass-card info-card">
              <h3 class="card-title">需求概要</h3>
              <div class="info-item">
                <label>关联需求</label>
                <div
                  class="info-content highlight-link"
                  @click="$router.push(`/demand/${orderDetail.demandId}`)"
                >
                  {{ orderDetail.demandTitle }}
                </div>
              </div>
              <div class="info-row">
                <div class="info-item">
                  <label>报酬金额</label>
                  <div class="info-content reward-text">
                    ￥{{ orderDetail.reward }}
                  </div>
                </div>
                <div class="info-item">
                  <label>订单编号</label>
                  <div class="info-content mono">
                    #{{ orderDetail.orderId }}
                  </div>
                </div>
              </div>
            </div>

            <div class="glass-card info-card">
              <h3 class="card-title">时间节点</h3>
              <div class="info-item">
                <label>创建时间</label>
                <div class="info-content">{{ orderDetail.createdDate }}</div>
              </div>
              <div class="info-item">
                <label>任务截止</label>
                <div class="info-content">{{ orderDetail.deadline }}</div>
              </div>
              <div v-if="orderDetail.completedDate" class="info-item">
                <label>完成时间</label>
                <div class="info-content">{{ orderDetail.completedDate }}</div>
              </div>
            </div>

            <!-- 合作评价展示区 -->
            <div
              class="glass-card info-card evaluation-results"
              v-if="orderReviews && orderReviews.length > 0"
            >
              <h3 class="card-title">合作评价</h3>

              <!-- 只有一方评价时的提示 -->
              <div v-if="status === '待评价'" class="privacy-tip">
                <span class="tip-icon">🔒</span>
                <span
                  >评价互见功能已开启：只有双方都完成评价后，才能查看对方的具体内容。目前您只能看到自己的评价。</span
                >
              </div>

              <div class="reviews-list">
                <div
                  v-for="rev in orderReviews"
                  :key="rev.reviewId"
                  class="review-item"
                >
                  <div class="rev-user-info">
                    <div
                      class="user-avatar mini"
                      :class="{ taker: rev.fromUserId === orderDetail.takerId }"
                    >
                      {{ rev.fromUserName?.slice(0, 1) || "👤" }}
                    </div>
                    <div class="rev-meta">
                      <div class="rev-meta__top">
                        <span class="rev-user">{{ rev.fromUserName }}</span>
                        <span
                          class="rev-role-tag"
                          :class="rev.fromUserId === orderDetail.publisherId ? 'role-publisher' : 'role-taker'"
                        >
                          {{ rev.fromUserId === orderDetail.publisherId ? '需求方' : '协助方' }}
                        </span>
                      </div>
                      <span class="rev-date" v-if="rev.createdDate">{{
                        new Date(rev.createdDate).toLocaleDateString()
                      }}</span>
                    </div>
                  </div>
                  <div class="rev-score-row">
                    <div class="stars-wrapper">
                      <div class="stars-display-fixed">
                        <span class="star-base">★★★★★</span>
                        <span
                          class="star-fill"
                          :style="{ width: ((rev.score || 0) / 5) * 100 + '%' }"
                          >★★★★★</span
                        >
                      </div>
                      <span class="score-num">{{
                        (rev.score || 0).toFixed(1)
                      }}</span>
                    </div>
                  </div>
                  <p v-if="editingReviewId !== rev.reviewId" class="rev-text">{{ rev.content }}</p>
                  <div v-else class="edit-review-form">
                    <div class="score-input-group">
                      <input
                        v-model.number="editReviewScore"
                        type="number" min="0" max="5" step="0.1"
                        class="score-input"
                        @blur="editReviewScore = Number(Number(editReviewScore).toFixed(1))"
                      />
                    </div>
                    <textarea v-model="editReviewContent" class="textarea-line"></textarea>
                    <div class="edit-review-actions">
                      <button class="primary-button" @click="handleUpdateReview" :disabled="submitLocked">保存</button>
                      <button class="secondary-button" @click="cancelEditReview">取消</button>
                    </div>
                  </div>
                  <div v-if="rev.fromUserId === currentUserId && editingReviewId !== rev.reviewId && status !== '已完成'" class="review-own-actions">
                    <button class="text-btn" @click="startEditReview(rev)">编辑</button>
                    <button class="text-btn text-btn--danger" @click="handleDeleteReview(rev.reviewId)">删除</button>
                  </div>
                </div>
              </div>
            </div>

            <div
              class="glass-card info-card evaluation-results"
              v-else-if="status === '已完成'"
            >
              <h3 class="card-title">合作评价</h3>
              <p class="empty-tip">暂无评价记录</p>
            </div>
          </div>

          <!-- 右侧：人员与操作 -->
          <aside class="grid-aside">
            <div class="glass-card participant-card">
              <h3 class="card-title">项目成员</h3>
              <div class="user-item">
                <div class="user-role">发布方</div>
                <div class="user-body">
                  <div class="user-avatar">
                    {{ orderDetail.publisherName?.slice(0, 1) }}
                  </div>
                  <span class="user-name">{{ orderDetail.publisherName }}</span>
                  <span
                    v-if="
                      orderDetail.status === '待评价' && orderDetail.myComplete
                    "
                    class="complete-badge"
                    >已完成任务</span
                  >
                  <span
                    v-if="
                      orderDetail.status === '待评价' && !orderDetail.myComplete
                    "
                    class="pending-badge"
                    >完成中...</span
                  >
                  <button
                    v-if="currentUserId && currentUserId !== orderDetail.publisherId"
                    class="contact-btn"
                    @click="contactUser(orderDetail.publisherId)"
                  >
                    <Comment size="14" style="transform: translateY(2.5px)" />
                    联系
                  </button>
                </div>
              </div>
              <div class="user-divider"></div>
              <div class="user-item">
                <div class="user-role">接单方</div>
                <div class="user-body">
                  <div class="user-avatar taker">
                    {{ orderDetail.takerName?.slice(0, 1) }}
                  </div>
                  <span class="user-name">{{ orderDetail.takerName }}</span>
                  <span
                    v-if="
                      orderDetail.status === '待评价' &&
                      orderDetail.peerComplete
                    "
                    class="complete-badge"
                    >已完成任务</span
                  >
                  <span
                    v-if="
                      orderDetail.status === '待评价' &&
                      !orderDetail.peerComplete
                    "
                    class="pending-badge"
                    >完成中...</span
                  >
                  <button
                    v-if="currentUserId && currentUserId !== orderDetail.takerId"
                    class="contact-btn"
                    @click="contactUser(orderDetail.takerId)"
                  >
                    <Comment size="14" style="transform: translateY(2.5px)" />
                    联系
                  </button>
                </div>
              </div>
            </div>

            <!-- 纠纷入口：任何阶段均可发起 -->
            <div class="action-section" v-if="canDispute">
              <div class="action-card glass-card">
                <h3 class="card-title">纠纷处理</h3>
                <p v-if="existingDispute" class="dispute-existing">
                  该订单已有纠纷 #{{ existingDispute.disputeId }}（{{ existingDispute.status }}）
                </p>
                <template v-else>
                  <button
                    v-if="!showDisputeForm"
                    class="danger-button full-width"
                    type="button"
                    @click="showDisputeForm = true"
                  >
                    <BalanceTwo size="16" style="vertical-align: middle; transform: translateY(2.5px)" />
                    发起纠纷
                  </button>
                  <div v-else class="dispute-form">
                    <textarea
                      v-model="disputeReason"
                      class="textarea-line"
                      placeholder="请描述纠纷原因..."
                    ></textarea>
                    <div class="dispute-form-actions">
                      <button
                        class="danger-button"
                        type="button"
                        @click="handleCreateDispute"
                        :disabled="submitLocked || !disputeReason.trim()"
                      >
                        确认发起
                      </button>
                      <button
                        class="secondary-button"
                        type="button"
                        @click="showDisputeForm = false"
                      >
                        取消
                      </button>
                    </div>
                  </div>
                </template>
              </div>
            </div>

            <div
              class="action-section"
              v-if="
                status === '进行中' ||
                (status === '待评价' && !hasRated)
              "
            >
              <div class="action-card glass-card">
                <h3 class="card-title">订单操作</h3>

                <div class="action-buttons-vertical" v-if="status === '进行中'">
                  <template v-if="!orderDetail.myComplete">
                    <button
                      class="primary-button full-width"
                      type="button"
                      @click="handleComplete"
                      :disabled="submitLocked"
                    >
                      确认完成订单
                    </button>
                  </template>
                  <template v-else>
                    <div class="confirmed-notice">已确认完成 ✓</div>
                    <button
                      class="secondary-button full-width"
                      type="button"
                      @click="handleRevokeComplete"
                      :disabled="submitLocked"
                    >
                      撤销完成确认
                    </button>
                  </template>

                  <template v-if="!orderDetail.myCancel">
                    <button
                      class="secondary-button full-width"
                      type="button"
                      @click="handleCancel"
                      :disabled="submitLocked"
                    >
                      申请取消订单
                    </button>
                  </template>
                  <template v-else>
                    <div class="confirmed-notice">已申请取消</div>
                    <button
                      class="secondary-button full-width"
                      type="button"
                      @click="handleRevokeCancel"
                      :disabled="submitLocked"
                    >
                      撤销取消申请
                    </button>
                  </template>
                </div>

                <div
                  v-if="status === '待评价' && !hasRated"
                  class="review-form"
                >
                  <p class="review-label">评价合作体验</p>

                  <div class="score-input-group">
                    <div class="stars-display">
                      <div class="stars-bg">
                        <span v-for="i in 5" :key="i">★</span>
                      </div>
                      <div
                        class="stars-fg"
                        :style="{ width: (score / 5) * 100 + '%' }"
                      >
                        <span v-for="i in 5" :key="i">★</span>
                      </div>
                    </div>
                    <input
                      v-model.number="score"
                      type="number"
                      min="0"
                      max="5"
                      step="0.1"
                      class="score-input"
                      placeholder="评分 (0.0 - 5.0)"
                      @blur="score = Number(Number(score).toFixed(1))"
                    />
                  </div>

                  <textarea
                    v-model="reviewContent"
                    class="textarea-line"
                    placeholder="写下您的评价内容，这能帮助他人更好地了解对方..."
                  ></textarea>
                  <button
                    class="primary-button full-width"
                    type="button"
                    @click="handleSubmitReview"
                    :disabled="submitLocked"
                  >
                    提交评价
                  </button>
                </div>
              </div>
            </div>
          </aside>
        </div>
      </section>
    </section>
  </PageLayout>
</template>

<style scoped>
.order-detail-container {
  display: flex;
  flex-direction: column;
  gap: 24px;
  animation: fadeIn 0.5s ease-out;
}

/* 顶部状态横幅 */
.status-banner {
  display: flex;
  align-items: center;
  padding: 24px 32px;
  border-radius: 16px;
  color: white;
  position: relative;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.status-icon {
  font-size: 2.5rem;
  margin-right: 20px;
  background: rgba(255, 255, 255, 0.2);
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.status-info {
  flex: 1;
}

.status-text {
  font-size: 1.8rem;
  font-weight: 800;
  margin: 0;
  letter-spacing: 1px;
}

.status-tip {
  margin: 4px 0 0;
  opacity: 0.9;
  font-size: 0.95rem;
}

.badge--run {
  background: linear-gradient(135deg, var(--color-primary), #6a11cb);
}
.badge--wait {
  background: linear-gradient(135deg, var(--warning), #f89b29);
}
.badge--done {
  background: linear-gradient(135deg, var(--success), #28a745);
}
.badge--cancel {
  background: linear-gradient(135deg, var(--error), #dc3545);
}
.badge--dispute {
  background: linear-gradient(135deg, #ff7a45, #ff9f5a);
}

.back-pill-btn {
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: white;
  padding: 8px 16px;
  border-radius: 99px;
  cursor: pointer;
  backdrop-filter: blur(4px);
  transition: all 0.3s;
  font-weight: 600;
}

.back-pill-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateX(-4px);
}

/* 详情网格 */
.detail-grid {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 24px;
}

.grid-main {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.info-card {
  padding: 24px;
  border-bottom: 2px solid var(--color-primary); /* 强调条 */
}

.card-title {
  font-size: 1.1rem;
  font-weight: 700;
  margin-top: 0;
  margin-bottom: 20px;
  color: var(--color-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-title::before {
  content: "";
  width: 4px;
  height: 18px;
  background: var(--color-primary);
  border-radius: 2px;
}

.info-item {
  margin-bottom: 16px;
}

.info-item label {
  display: block;
  font-size: 0.85rem;
  color: var(--color-text-soft);
  margin-bottom: 6px;
}

.info-content {
  font-weight: 600;
  font-size: 1.05rem;
  color: var(--color-text);
}

.info-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  border-top: 1px dashed var(--line-default);
  padding-top: 16px;
  margin-top: 16px;
}

.highlight-link {
  color: var(--color-primary);
  cursor: pointer;
  text-decoration: underline;
}

.reward-text {
  color: #ff4d4f;
  font-size: 1.4rem;
  font-weight: 800;
}

.mono {
  font-family: "Courier New", Courier, monospace;
}

/* 侧边信息 */
.grid-aside {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.participant-card {
  padding: 20px;
}

.user-item {
  padding: 8px 0;
}

.user-role {
  font-size: 0.75rem;
  color: var(--color-text-soft);
  margin-bottom: 8px;
}

.user-body {
  display: flex;
  align-items: center;
  gap: 12px;
}

.contact-btn {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border: 1px solid var(--color-primary);
  border-radius: 999px;
  background: transparent;
  color: var(--color-primary);
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
}

.contact-btn:hover {
  background: var(--color-primary-soft);
  transform: translateY(-1px);
}

.user-avatar {
  width: 40px;
  height: 40px;
  background: var(--color-primary);
  color: white;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-weight: bold;
}

.user-avatar.taker {
  background: var(--brand-accent);
}

.user-name {
  font-weight: 700;
}

.user-divider {
  height: 1px;
  background: var(--line-default);
  margin: 12px 0;
}

/* 操作卡片 */
.action-card {
  padding: 20px;
  border-top: 4px solid var(--color-primary);
}

.action-buttons-vertical {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.full-width {
  width: 100%;
  justify-content: center;
}

/* 评价表单 */
.review-form {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.review-label {
  font-size: 0.9rem;
  font-weight: 600;
  margin-bottom: 4px;
}

.score-input-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  margin: 10px 0 16px;
}

.score-input {
  width: 180px;
  padding: 10px 14px;
  border: 2px solid var(--color-primary-soft);
  border-radius: 12px;
  background: var(--bg-soft);
  color: var(--color-primary);
  font-weight: 800;
  font-size: 1.2rem;
  outline: none;
  text-align: center;
  transition: all 0.3s;
}

.score-input:focus {
  border-color: var(--color-primary);
  background: white;
  box-shadow: 0 0 0 4px var(--color-primary-soft);
}

/* 隐藏 Chrome, Safari, Edge, Opera 的调节箭头 */
.score-input::-webkit-outer-spin-button,
.score-input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

/* 隐藏 Firefox 的调节箭头 */
.score-input[type="number"] {
  -moz-appearance: textfield;
}

.privacy-tip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  background: rgba(var(--color-primary-rgb), 0.05);
  border-left: 4px solid var(--color-primary);
  border-radius: 8px;
  margin-bottom: 20px;
  font-size: 0.88rem;
  color: var(--color-text-soft);
  line-height: 1.5;
}

.tip-icon {
  font-size: 1.2rem;
}

.stars-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
}

.stars-display {
  position: relative;
  font-size: 1.5rem;
  width: 130px; /* 5 stars space */
  display: inline-block;
  line-height: 1;
}

.stars-bg {
  color: #ddd;
  display: flex;
  gap: 2px;
}

.stars-fg {
  color: #ffc107;
  position: absolute;
  top: 0;
  left: 0;
  overflow: hidden;
  display: flex;
  gap: 2px;
  white-space: nowrap;
}

/* 合作评价列表 */
.reviews-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.review-item {
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line-default);
}

.review-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.rev-user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.user-avatar.mini {
  width: 24px;
  height: 24px;
  font-size: 0.7rem;
  border-radius: 6px;
}

.rev-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
  gap: 2px;
}

.rev-meta__top {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rev-user {
  font-weight: 700;
  font-size: 0.95rem;
}

.rev-role-tag {
  font-size: 0.7rem;
  font-weight: 600;
  padding: 1px 8px;
  border-radius: 999px;
}

.role-publisher {
  background: rgba(24, 144, 255, 0.1);
  color: #1890ff;
  border: 1px solid #1890ff;
}

.role-taker {
  background: rgba(82, 196, 26, 0.1);
  color: #52c41a;
  border: 1px solid #52c41a;
}

.rev-date {
  font-size: 0.7rem;
  color: var(--color-text-soft);
}

.rev-score-row {
  margin: 8px 0;
}

.stars-display-fixed {
  position: relative;
  font-size: 1.2rem;
  display: inline-block;
  color: #ddd;
  line-height: 1;
}

.star-fill {
  position: absolute;
  top: 0;
  left: 0;
  color: #ffc107;
  overflow: hidden;
  white-space: nowrap;
}

.empty-tip {
  color: var(--color-text-soft);
  text-align: center;
  padding: 20px 0;
  font-style: italic;
}

.score-num {
  font-weight: 800;
  font-size: 1rem;
  color: var(--color-primary);
}

.rev-text {
  font-size: 0.95rem;
  line-height: 1.5;
  color: var(--color-text);
  margin: 0;
  white-space: pre-wrap;
}

.complete-badge,
.pending-badge {
  font-size: 0.7rem;
  padding: 2px 6px;
  border-radius: 4px;
  margin-left: 8px;
}

.complete-badge {
  background: rgba(82, 196, 26, 0.1);
  color: #52c41a;
  border: 1px solid #52c41a;
}

.pending-badge {
  background: rgba(250, 173, 20, 0.1);
  color: #faad14;
  border: 1px solid #faad14;
}

.textarea-line {
  width: 100%;
  min-height: 100px;
  padding: 12px;
  border: 1px solid var(--line-default);
  border-radius: 10px;
  background: var(--bg-soft);
  color: var(--color-text);
  font-size: 0.95rem;
  outline: none;
  resize: vertical;
  transition: border-color 0.3s;
}

.textarea-line:focus {
  border-color: var(--color-primary);
  background: white;
  box-shadow: 0 0 0 4px var(--color-primary-soft);
}

.dispute-existing {
  font-size: 0.9rem;
  color: var(--color-text);
  margin: 0;
}

.dispute-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.dispute-form .textarea-line {
  min-height: 100px;
}

.dispute-form-actions {
  display: flex;
  gap: 10px;
}

.confirmed-notice {
  text-align: center;
  padding: 8px;
  font-size: 0.85rem;
  color: var(--color-text-soft);
  background: var(--bg-soft);
  border-radius: 8px;
  font-weight: 600;
}

.review-own-actions {
  display: flex;
  gap: 8px;
  margin-top: 6px;
}

.text-btn {
  background: none;
  border: none;
  color: var(--color-primary);
  font-size: 0.8rem;
  cursor: pointer;
  padding: 2px 0;
}

.text-btn--danger {
  color: var(--error);
}

.text-btn:hover {
  text-decoration: underline;
}

.edit-review-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 8px;
}

.edit-review-form .score-input {
  width: 120px;
}

.edit-review-form .textarea-line {
  min-height: 60px;
}

.edit-review-actions {
  display: flex;
  gap: 8px;
}

/* 评价展示样式 */
.reviews-display {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line-default);
}

.review-item-mini {
  background: var(--bg-soft);
  padding: 10px;
  border-radius: 8px;
  font-size: 0.85rem;
}

.rev-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}

.rev-user {
  font-weight: 700;
  color: var(--color-primary);
}

.rev-score {
  color: #ffc107;
  font-weight: 700;
}

.rev-text {
  color: var(--color-text-soft);
  line-height: 1.4;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 兼容原有样式 */
.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  gap: 16px;
}

/* 权限不足显示 */
.access-denied-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 500px;
  gap: 20px;
  padding: 40px 20px;
  text-align: center;
}

.denied-icon {
  font-size: 4rem;
  opacity: 0.8;
}

.access-denied-state h2 {
  font-size: 1.8rem;
  font-weight: 800;
  color: var(--color-text);
  margin: 0;
}

.denied-reason {
  font-size: 1.1rem;
  color: var(--color-text-soft);
  margin: 0;
  max-width: 400px;
}

.denied-tip {
  font-size: 0.95rem;
  color: var(--color-text-dim);
  max-width: 500px;
  line-height: 1.6;
  margin: 0;
}
</style>
