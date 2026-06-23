<!--
  DemandDetailView - 需求详情页
  功能说明：
  - 根据路由参数 ID 获取需求详情
  - 显示需求标题、作者、报酬、截止时间、地点、详细描述等信息
  - 支持收藏/取消收藏功能
  - 支持接取订单功能
  - 支持查看关联订单（先根据需求 ID 查询订单 ID，再跳转）
  - 加载状态和错误状态处理
-->

<script setup>
import { onMounted, ref, computed } from "vue";
import { useRouter, useRoute } from "vue-router";
import { Star, Caution } from "@icon-park/vue-next";
import PageLayout from "../components/PageLayout.vue";
import ImageGrid from "../components/ImageGrid.vue";
import CommentSection from "../components/CommentSection.vue";
import { getDemandDetail, deleteDemand } from "@/services/contentApi";
import { createOrder } from "@/services/orderApi";
import { getUserCredit } from "@/services/creditApi";
import {
  getOrderRequestsByDemand,
  approveOrderRequest,
  rejectOrderRequest,
  createOrderRequest,
  cancelOrderRequest,
} from "@/services/orderRequestApi";
import { getCurrentUser } from "@/services/httpClient";
import { useContentActions } from "../composables/useContentActions";
import { toChineseDemandStatus } from "../utils/statusConverter";
import { useDialog } from "../composables/useDialog";

const { toast, confirm } = useDialog();

const router = useRouter();
const route = useRoute();
const id = route.params.id;
const { handleToggleFavorite, goToAuthorSpace } = useContentActions();

// ===== 用户信息 =====
const user = getCurrentUser();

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

// ===== 页面数据状态 =====
const demandDetail = ref(null);
const authorCredit = ref(null);
const loading = ref(true);
const error = ref(null);
const associatedOrderId = ref(null);
const sentRequest = ref(null);
const reportVisible = ref(false);
const reportReason = ref("");

// ===== 弹窗控制 =====
const showRequestsModal = ref(false);
const showTakeModal = ref(false);
const showCancelModal = ref(false);
const showDeleteConfirmModal = ref(false);
const orderRequests = ref([]);
const requestsLoading = ref(false);

const isAuthor = computed(() => {
  return (
    user && demandDetail.value && String(user.userId) === String(demandDetail.value.authorId)
  );
});

// ===== 数据获取函数 =====
async function fetchDetail() {
  loading.value = true;
  error.value = null;

  try {
    const response = await getDemandDetail(id);
    const detail = response?.data || response;

    // 映射字段以适配 useContentActions
    detail.id = detail.contentId;
    detail.type = "demand";
    // 后端 DemandDetailResponse 现已包含 favorited 和 commentCount 字段，直接使用
    detail.favorite = detail.favorited || false;
    detail.commentCount = detail.commentCount || 0;

    demandDetail.value = detail;

    // 获取作者信用信息
    if (detail.authorId) {
      try {
        const creditRes = await getUserCredit(detail.authorId);
        authorCredit.value = creditRes?.data || creditRes;
      } catch (cErr) {
        console.error("加载作者信用失败:", cErr);
      }
    }

    // 从需求详情中获取关联订单
    associatedOrderId.value = detail.orderId || null;

    // 检查自己是否发过请求
    if (user && !isAuthor.value) {
      const reqRes = await getOrderRequestsByDemand(id);
      const requests = reqRes?.data || reqRes || [];
      sentRequest.value =
        requests.find((r) => r.takerId === user.userId) || null;
    }
  } catch (err) {
    error.value =
      err instanceof Error ? err.message : "加载需求详情失败，请稍后重试。";
  } finally {
    loading.value = false;
  }
}

// ===== 业务逻辑函数 =====
async function handleTakeOrderConfirm() {
  showTakeModal.value = false;
  try {
    const needApproval = demandDetail.value?.needApproval !== false;

    if (needApproval) {
      const res = await createOrderRequest({ demandId: Number(id) });
      toast(
        res?.data?.message ||
          res?.message ||
          "已发送接单请求，请等待发布方确认",
        "success",
      );
    } else {
      const res = await createOrder({ demandId: id });
      toast(
        res?.data?.message || res?.message || "接单成功，已生成订单",
        "success",
      );
    }
    await fetchDetail();
  } catch (err) {
    toast(err.message || "操作失败，请稍后重试", "error");
  }
}

async function handleCancelConfirm() {
  if (!sentRequest.value) return;
  showCancelModal.value = false;
  try {
    await cancelOrderRequest(sentRequest.value.requestId);
    toast("已取消接单请求", "success");
    sentRequest.value = null;
  } catch (err) {
    toast(err.message || "取消失败", "error");
  }
}

function handleActionButton() {
  if (sentRequest.value) {
    showCancelModal.value = true;
  } else {
    showTakeModal.value = true;
  }
}

function submitReport() {
  if (!reportReason.value.trim()) {
    toast("请输入举报理由", "warning");
    return;
  }
  toast("举报已提交，我们会尽快处理。", "info");
  reportVisible.value = false;
  reportReason.value = "";
}

async function handleDeleteConfirm() {
  showDeleteConfirmModal.value = false;
  try {
    await deleteDemand(id);
    toast("需求已成功删除", "success");
    router.push("/home");
  } catch (err) {
    toast(err.message || "删除失败", "error");
  }
}

async function openOrder() {
  if (associatedOrderId.value) {
    router.push(`/orders/${associatedOrderId.value}`);
  } else {
    toast("未找到相关订单", "error");
  }
}

async function openOrderRequests() {
  showRequestsModal.value = true;
  requestsLoading.value = true;
  try {
    const res = await getOrderRequestsByDemand(id);
    orderRequests.value = res?.data || res;
  } catch (err) {
    console.error("获取请求列表失败:", err);
    toast("无法加载请求列表", "error");
  } finally {
    requestsLoading.value = false;
  }
}

async function handleApprove(requestId) {
  const ok = await confirm("确定要同意该接单请求并创建订单吗？", { title: "确认操作" });
  if (!ok) return;
  try {
    await approveOrderRequest(requestId);
    toast("已同意接单，订单已创建", "success");
    showRequestsModal.value = false;
    fetchDetail();
  } catch (err) {
    toast(err.message || "操作失败", "error");
  }
}

async function handleReject(requestId) {
  const ok = await confirm("确定要拒绝该请求吗？", { title: "确认操作", danger: true });
  if (!ok) return;
  try {
    await rejectOrderRequest(requestId);
    toast("已拒绝该请求", "success");
    orderRequests.value = orderRequests.value.filter(
      (r) => r.requestId !== requestId,
    );
  } catch (err) {
    toast(err.message || "操作失败", "error");
  }
}

onMounted(() => {
  fetchDetail();
});
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <!-- 加载状态 -->
      <section v-if="loading" class="glass-card loading-card">
        <div class="loading-spinner">加载中...</div>
      </section>

      <!-- 错误状态 -->
      <section v-else-if="error" class="glass-card error-card">
        <div class="error-message">
          <h2>加载失败</h2>
          <p>{{ error }}</p>
          <button class="secondary-button" @click="fetchDetail">
            重新加载
          </button>
        </div>
      </section>

      <!-- 详情内容 -->
      <section v-else class="glass-card">
        <div class="detail-header">
          <div class="header-content">
            <div class="title-row">
              <h1
                :class="['design-title', { 'title-link': associatedOrderId }]"
                @click="associatedOrderId && openOrder()"
                :title="associatedOrderId ? '点击跳转至订单详情' : ''"
              >
                {{ demandDetail.title }}
              </h1>
              <span
                v-if="demandDetail.demandStatus"
                :class="['demand-status-badge', `demand-status--${demandDetail.demandStatus.toLowerCase()}`]"
              >
                {{ toChineseDemandStatus(demandDetail.demandStatus) }}
              </span>
            </div>
            <div v-if="demandDetail.tags && demandDetail.tags.length > 0" class="meta-tags">
              <span
                v-for="tag in demandDetail.tags"
                :key="tag"
                class="tag"
              >
                {{ tag }}
              </span>
            </div>
          </div>
        </div>

        <div class="design-desc">
          <div class="desc-item">
            <span class="desc-label">作者：</span>
            <span class="desc-value">{{ demandDetail.authorName }}</span>
          </div>
          <div class="desc-item">
            <span class="desc-label">报酬：</span>
            <span class="desc-value reward">{{ demandDetail.reward }}元</span>
          </div>
          <div class="desc-item">
            <span class="desc-label">截止时间：</span>
            <span class="desc-value">{{ demandDetail.deadline }}</span>
          </div>
          <div class="desc-item">
            <span class="desc-label">地点：</span>
            <span class="desc-value">{{ demandDetail.location }}</span>
          </div>
        </div>

        <div
          class="author-card clickable"
          @click="goToAuthorSpace(demandDetail.authorId)"
        >
          <div class="author-details">
            <h4>{{ demandDetail.authorName }}</h4>
            <p v-if="authorCredit">
              信用等级：{{ authorCredit.level }}
            </p>
            <p v-else>信用信息加载中...</p>
          </div>
        </div>

        <div class="content-divider"></div>

        <div class="content-section">
          <h3 class="section-title">需求详情</h3>
          <article class="content-box">
            {{ demandDetail.description || demandDetail.content }}
          </article>

          <!-- 图片展示区域 -->
          <div
            v-if="demandDetail.images && demandDetail.images.length > 0"
            class="image-area"
          >
            <ImageGrid :images="demandDetail.images" />
          </div>
        </div>

        <div v-if="demandDetail.requirements" class="content-section">
          <h3 class="section-title">需求要求</h3>
          <ul class="requirements-list">
            <li v-for="(req, idx) in demandDetail.requirements" :key="idx">
              {{ req }}
            </li>
          </ul>
        </div>

        <!-- 操作按钮 -->
        <div class="action-row detail-action-row">
          <button
            v-if="isAuthor && !associatedOrderId && demandDetail.demandStatus === 'OPEN'"
            class="secondary-button"
            type="button"
            @click="openOrderRequests"
          >
            查看接单请求
          </button>

          <button
            v-if="!isAuthor && !associatedOrderId && demandDetail.demandStatus === 'OPEN'"
            :class="
              sentRequest ? 'secondary-button cancel-req-btn' : 'primary-button'
            "
            type="button"
            @click="handleActionButton"
          >
            {{ sentRequest ? "取消接单" : "接取订单" }}
          </button>

          <!-- 如果已有申请但已有其他人接单了 -->
          <button
            v-if="!isAuthor && associatedOrderId && sentRequest"
            class="secondary-button cancel-req-btn"
            type="button"
            @click="showCancelModal = true"
          >
            取消接单 (他人已接单)
          </button>

          <button
            v-if="associatedOrderId"
            class="secondary-button"
            type="button"
            @click="openOrder"
          >
            查看订单
          </button>

          <div class="spacer"></div>

          <button
            :class="[
              'favorite-btn-bottom',
              { 'favorite-btn--active': demandDetail.favorite },
            ]"
            type="button"
            @click="handleToggleFavorite(demandDetail)"
          >
            <Star
              :theme="demandDetail.favorite ? 'filled' : 'outline'"
              size="16"
              fill="currentColor"
              style="vertical-align: middle; transform: translateY(2.5px)"
            />
            {{ demandDetail.favorite ? "已收藏" : "收藏" }}
          </button>

          <button
            class="favorite-btn-bottom"
            type="button"
            @click="reportVisible = !reportVisible"
          >
            <span v-if="reportVisible">✖ 取消</span>
            <span v-else>
              <Caution
                theme="outline"
                size="14"
                style="vertical-align: middle; transform: translateY(2.5px)"
              />
              举报
            </span>
          </button>

          <!-- 右侧删除按钮（仅作者可见，且未有订单） -->
          <button
            v-if="isAuthor && !demandDetail.orderId && demandDetail.demandStatus === 'OPEN'"
            class="danger-button delete-btn"
            type="button"
            @click="showDeleteConfirmModal = true"
          >
            删除需求
          </button>
        </div>

        <!-- 举报框 -->
        <div v-if="reportVisible" class="report-box">
          <textarea
            v-model="reportReason"
            class="textarea-line"
            placeholder="请输入举报理由"
          ></textarea>
          <div class="report-box-footer">
            <button class="secondary-button" @click="reportVisible = false">
              取消
            </button>
            <button class="danger-button" @click="submitReport">
              提交举报
            </button>
          </div>
        </div>

        <!-- 评论区组件 -->
        <CommentSection
          ref="commentSectionRef"
          :target-id="demandDetail.contentId"
          target-type="demand"
          @comment-added="demandDetail.commentCount++"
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

    <!-- 弹窗部分 -->

    <!-- 1. 作者查看接单请求列表 -->
    <div
      v-if="showRequestsModal"
      class="modal-overlay"
      @click.self="showRequestsModal = false"
    >
      <div class="modal-content glass-card">
        <div class="modal-header">
          <h3 class="modal-title">接单请求列表</h3>
          <button class="close-btn" @click="showRequestsModal = false">
            ×
          </button>
        </div>

        <div class="requests-body" v-if="!requestsLoading">
          <div v-if="orderRequests.length === 0" class="empty-state">
            暂无接单请求
          </div>
          <div
            v-else
            v-for="req in orderRequests"
            :key="req.requestId"
            class="request-card"
          >
            <div class="request-user">
              <div class="req-avatar">{{ req.takerName?.slice(0, 1) }}</div>
              <div class="req-info">
                <span class="req-name">{{ req.takerName }}</span>
                <span class="req-date">申请时间: {{ req.createdDate }}</span>
              </div>
            </div>
            <div class="request-actions">
              <button
                class="action-btn approve"
                @click="handleApprove(req.requestId)"
              >
                同意
              </button>
              <button
                class="action-btn reject"
                @click="handleReject(req.requestId)"
              >
                拒绝
              </button>
            </div>
          </div>
        </div>
        <div v-else class="requests-loading">正在加载接单请求...</div>
      </div>
    </div>

    <!-- 2. 接收者接单确认弹窗 -->
    <div
      v-if="showTakeModal"
      class="modal-overlay"
      @click.self="showTakeModal = false"
    >
      <div class="modal-content glass-card mini-modal">
        <div class="modal-header">
          <h3 class="modal-title">
            {{
              demandDetail?.needApproval === false ? "确认接单" : "确认申请接单"
            }}
          </h3>
          <button class="close-btn" @click="showTakeModal = false">×</button>
        </div>
        <div class="modal-body">
          <p>
            {{
              demandDetail?.needApproval === false
                ? "您确定要接取该订单吗？该需求无需审核，接取后将直接生成订单。"
                : "您确定要申请接取该需求吗？"
            }}
          </p>
          <p v-if="demandDetail?.needApproval !== false" class="modal-tip">
            申请发送后需要发布者确认。
          </p>
        </div>
        <div class="modal-footer">
          <button class="secondary-button" @click="showTakeModal = false">
            取消
          </button>
          <button class="primary-button" @click="handleTakeOrderConfirm">
            {{ demandDetail?.needApproval === false ? "确认接单" : "确定申请" }}
          </button>
        </div>
      </div>
    </div>

    <!-- 3. 接收者确认取消接单弹窗 -->
    <div
      v-if="showCancelModal"
      class="modal-overlay"
      @click.self="showCancelModal = false"
    >
      <div class="modal-content glass-card mini-modal">
        <div class="modal-header">
          <h3 class="modal-title">取消接单申请</h3>
          <button class="close-btn" @click="showCancelModal = false">×</button>
        </div>
        <div class="modal-body">
          <p>您确定要取消该接单申请吗？</p>
        </div>
        <div class="modal-footer">
          <button class="secondary-button" @click="showCancelModal = false">
            暂不取消
          </button>
          <button class="danger-button" @click="handleCancelConfirm">
            确认取消
          </button>
        </div>
      </div>
    </div>

    <!-- 4. 作者确认删除弹窗 -->
    <div
      v-if="showDeleteConfirmModal"
      class="modal-overlay"
      @click.self="showDeleteConfirmModal = false"
    >
      <div class="modal-content glass-card mini-modal">
        <div class="modal-header">
          <h3 class="modal-title">确认删除需求</h3>
          <button class="close-btn" @click="showDeleteConfirmModal = false">
            ×
          </button>
        </div>
        <div class="modal-body">
          <p>您确定要删除该需求吗？</p>
          <p class="modal-tip">删除后内容不可恢复，相关的请求也将关闭。</p>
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

.danger-button:hover {
  filter: brightness(1.1);
  transform: translateY(-1px);
}

.cancel-req-btn {
  border-color: var(--error);
  color: var(--error);
}

.cancel-req-btn:hover {
  background: rgba(220, 53, 69, 0.1);
  border-color: var(--error);
}

/* 页面特定样式 */
.loading-card,
.error-card {
  min-height: 400px;
  display: grid;
  place-items: center;
}

.loading-spinner {
  font-size: 1.1rem;
  color: var(--color-text);
}

.error-message {
  color: var(--error);
  margin-bottom: 12px;
}

.favorite-btn {
  padding: 0;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--bg-soft);
  border: 1px solid var(--line-default);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
  font-size: 1.2rem;
}

.favorite-btn:hover {
  background: var(--color-primary-soft);
  border-color: var(--color-primary);
}

.author-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--bg-soft);
  border-radius: 12px;
  margin-top: 12px;
}

.author-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.1rem;
}

.image-area {
  margin-top: 16px;
}

.action-row {
  display: flex;
  gap: 8px;
  margin-top: 16px;
  flex-wrap: wrap;
}

@media (max-width: 768px) {
  .action-row {
    flex-direction: column;
  }

  .primary-button,
  .secondary-button {
    width: 100%;
  }
}

.error-message {
  text-align: center;
  max-width: 400px;
}

.error-message h2 {
  margin: 0 0 12px;
  color: var(--error);
  font-size: 1.3rem;
}

.error-message p {
  margin: 0 0 20px;
  color: var(--color-text);
  line-height: 1.5;
}

.detail-header {
  position: relative;
  display: grid;
  gap: 16px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--line-default);
}

.favorite-btn {
  position: absolute;
  top: -8px;
  right: 0;
  width: 48px;
  height: 48px;
  border: 1px solid var(--line-default);
  border-radius: 50%;
  background: var(--bg-card);
  font-size: 24px;
  cursor: pointer;
  transition: all 0.2s ease;
  display: grid;
  place-items: center;
}

.favorite-btn:hover {
  border-color: var(--warning);
  background: var(--surface-card-translucent);
}

.favorite-btn--active {
  color: var(--warning);
  border-color: var(--warning);
  background: rgba(255, 193, 7, 0.1);
}

.header-content {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.title-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.design-title {
  margin: 0;
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--color-heading);
  line-height: 1.3;
}

.title-link {
  cursor: pointer;
  transition: color 0.2s ease;
}

.title-link:hover {
  color: var(--color-primary);
  text-decoration: underline;
}

.meta-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 2px;
}

/* 举报框 */
.report-box {
  margin-top: 16px;
  display: grid;
  gap: 12px;
  padding: 16px;
  background: rgba(220, 53, 69, 0.05);
  border-radius: 12px;
  border: 1px solid rgba(220, 53, 69, 0.2);
}

.report-box .textarea-line {
  min-height: 80px;
}

.report-box-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 评论区样式 */
.comment-box {
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid var(--line-default);
}

.side-title {
  font-size: 1.2rem;
  font-weight: 700;
  margin-bottom: 20px;
  color: var(--color-primary);
}

.send-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 12px;
  margin-bottom: 24px;
}

.reply-indicator {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  padding: 10px 16px;
  border-radius: 10px;
  margin-bottom: 12px;
  font-size: 0.95rem;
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
  padding: 4px 8px;
}

.comment-item {
  padding: 20px 0;
  border-bottom: 1px solid var(--line-default);
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.comment-author {
  color: var(--color-primary);
  font-weight: 700;
}

.comment-date {
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.comment-content {
  line-height: 1.6;
  margin-bottom: 12px;
  white-space: pre-wrap;
}

.comment-actions {
  display: flex;
  justify-content: flex-end;
  gap: 20px;
}

.action-btn {
  background: none;
  border: none;
  color: var(--color-text-soft);
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.9rem;
  padding: 4px 8px;
  border-radius: 6px;
  transition: all 0.2s;
}

.action-btn:hover {
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.action-btn--active {
  color: var(--color-primary);
  font-weight: 700;
}

/* 二级评论 */
.replies-area {
  margin-top: 16px;
  margin-left: 24px;
  padding: 16px;
  background: var(--bg-soft);
  border-radius: 12px;
  display: grid;
  gap: 16px;
}

.reply-item {
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--line-default);
}

.reply-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.reply-at {
  color: var(--color-primary);
  font-weight: 600;
  margin-right: 6px;
}

.empty-comments {
  text-align: center;
  padding: 40px;
  color: var(--color-text-soft);
  font-style: italic;
}

@media (max-width: 768px) {
  .send-row {
    grid-template-columns: 1fr;
  }

  .replies-area {
    margin-left: 12px;
  }
}

.tag {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-size: 0.82rem;
  font-weight: 600;
}

.design-desc {
  margin-top: 20px;
  display: grid;
  gap: 12px;
}

.desc-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.98rem;
}

.desc-label {
  font-weight: 600;
  color: var(--color-text);
  min-width: 80px;
}

.desc-value {
  color: var(--color-heading);
}

.desc-value.reward {
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--warning);
}

.content-divider {
  margin: 20px 0;
  height: 1px;
  background: var(--line-default);
}

.content-section {
  margin: 20px 0;
}

.section-title {
  margin: 0 0 12px;
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--color-heading);
}

.content-box {
  margin: 0;
  padding: 16px 0;
  color: var(--color-heading);
  line-height: 1.6;
  word-break: break-word;
}

.requirements-list {
  margin: 0;
  padding-left: 20px;
  list-style: disc;
}

.requirements-list li {
  margin: 8px 0;
  color: var(--color-text);
  line-height: 1.5;
}

.author-card {
  margin: 20px 0;
  padding: 16px;
  background: var(--bg-card);
  border: 1px solid var(--line-default);
  border-radius: 12px;
  transition: all 0.2s ease;
}

.author-card.clickable {
  cursor: pointer;
}

.author-card.clickable:hover {
  background: var(--bg-soft);
  transform: translateY(-2px);
  border-color: var(--color-primary-soft);
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.author-avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 1.4rem;
  flex-shrink: 0;
}

.author-details {
  display: grid;
  gap: 4px;
}

.author-details h4 {
  margin: 0;
  font-size: 1rem;
  font-weight: 700;
  color: var(--color-heading);
}

.author-details p {
  margin: 0;
  font-size: 0.85rem;
  color: var(--color-text);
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

.action-row {
  margin-top: 28px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}

.spacer {
  flex: 1;
}

.favorite-btn-bottom {
  padding: 10px 20px;
  border-radius: 99px;
  background: var(--bg-soft);
  border: 1px solid var(--line-default);
  color: var(--color-text);
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 6px;
}

.favorite-btn-bottom:hover {
  background: var(--color-primary-soft);
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.favorite-btn--active {
  background: var(--color-primary-soft);
  border-color: var(--color-primary);
  color: var(--color-primary);
}

/* 弹窗样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);
  backdrop-filter: blur(8px);
  display: grid;
  place-items: center;
  z-index: 1000;
  animation: fadeIn 0.3s ease;
}

.modal-content {
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  padding: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.2);
}

.modal-header {
  padding: 20px;
  border-bottom: 1px solid var(--line-default);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.modal-title {
  margin: 0;
  font-size: 1.2rem;
  color: var(--color-primary);
}

.close-btn {
  background: none;
  border: none;
  font-size: 1.8rem;
  cursor: pointer;
  color: var(--color-text-soft);
  line-height: 1;
}

.requests-body {
  padding: 20px;
  overflow-y: auto;
  flex: 1;
}

.request-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: var(--bg-soft);
  border-radius: 12px;
  margin-bottom: 12px;
  border: 1px solid var(--line-default);
}

.request-user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.req-avatar {
  width: 40px;
  height: 40px;
  background: var(--color-primary);
  color: white;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-weight: bold;
}

.req-info {
  display: flex;
  flex-direction: column;
}

.req-name {
  font-weight: 700;
}

.req-date {
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.request-actions {
  display: flex;
  gap: 8px;
}

.action-btn {
  padding: 6px 12px;
  border-radius: 6px;
  border: none;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.action-btn.approve {
  background: var(--color-primary);
  color: white;
}

.action-btn.reject {
  background: var(--bg-soft);
  border: 1px solid var(--error);
  color: var(--error);
}

.action-btn:hover {
  opacity: 0.8;
  transform: translateY(-2px);
}

.empty-state,
.requests-loading {
  text-align: center;
  padding: 40px;
  color: var(--color-text-soft);
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@media (max-width: 768px) {
  .detail-action-row {
    flex-direction: column;
  }
}

/* 新增：确认类小弹窗样式 */
.mini-modal {
  max-width: 400px;
}

.modal-body {
  padding: 24px 0;
  text-align: center;
}

.modal-body p {
  margin: 8px 0;
  color: var(--color-text);
  line-height: 1.5;
}

.modal-tip {
  font-size: 0.85rem;
  color: var(--color-text-soft);
  margin-top: 8px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 20px 20px;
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

.danger-button:hover {
  filter: brightness(1.1);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(220, 53, 69, 0.3);
}

.cancel-req-btn {
  border-color: var(--error) !important;
  color: var(--error) !important;
}

.cancel-req-btn:hover {
  background: rgba(220, 53, 69, 0.05) !important;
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

.demand-status-badge {
  display: inline-block;
  padding: 0.5em 0.75em;
  border-radius: 999px;
  font-size: 0.9rem;
  line-height: 1.3;
  font-weight: 700;
  flex-shrink: 0;
}

.demand-status--open {
  color: #166534;
  background: #dcfce7;
}

.demand-status--in_progress {
  color: #1e40af;
  background: #dbeafe;
}

.demand-status--completed {
  color: #6b21a8;
  background: #f3e8ff;
}

.demand-status--canceled {
  color: #991b1b;
  background: #fee2e2;
}

.demand-status--expired {
  color: #78716c;
  background: #f5f5f4;
}
</style>
