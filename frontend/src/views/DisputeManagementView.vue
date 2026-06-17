<!--
  DisputeManagementView - 纠纷/举报管理页面
  功能说明：
  - 搜索框：按ID或相关信息ID搜索
  - 纠纷和举报列表
  - 点击进入详情、查看投票结果、处理申诉/举报
-->

<script setup>
import { ref, computed, onMounted } from "vue";
import { Caution, Search, BalanceTwo } from "@icon-park/vue-next";
import { useDialog } from "../composables/useDialog";

const { toast, confirm } = useDialog();

import {
  getDisputeList,
  getReportList,
  adjudicateDispute,
  adjudicateReport,
} from "@/services/adminApi";

// ===== 页面状态 =====
const searchQuery = ref("");
const disputes = ref([]);
const reports = ref([]);
const loading = ref(false);
const error = ref(null);
const currentPage = ref(1);
const pageSize = 20;

// ===== 详情弹窗状态 =====
const showDetailModal = ref(false);
const detailType = ref("dispute"); // 'dispute' or 'report'
const selectedItem = ref(null);

// ===== 处理确认状态 =====
const showConfirmModal = ref(false);
const confirmAction = ref(null); // { type: 'dispute'/'report', item, decision, action }

// ===== 搜索函数 =====
async function handleSearch() {
  currentPage.value = 1;
  await fetchData();
}

// ===== 获取数据 =====
async function fetchData() {
  loading.value = true;
  error.value = null;
  try {
    const [disputesRes, reportsRes] = await Promise.all([
      getDisputeList({
        search: searchQuery.value,
        page: currentPage.value,
        pageSize,
        status: "closed", // 只获取已关闭的纠纷
      }),
      getReportList({
        search: searchQuery.value,
        page: currentPage.value,
        pageSize,
      }),
    ]);

    // 获取的纠纷已经是已关闭的，不需要再过滤
    disputes.value = disputesRes.data?.items || disputesRes.data || [];
    reports.value = (reportsRes.data?.items || reportsRes.data || []).filter(
      (r) => r.status !== "adjudicated",
    );
  } catch (err) {
    error.value = err instanceof Error ? err.message : "加载数据失败";
  } finally {
    loading.value = false;
  }
}

// ===== 详情弹窗函数 =====
function openDetail(item, type) {
  detailType.value = type;
  selectedItem.value = item;
  showDetailModal.value = true;
}

function closeDetail() {
  showDetailModal.value = false;
  selectedItem.value = null;
}

// ===== 处理申诉/举报 =====
function showAdjudicateConfirm(decision) {
  if (!selectedItem.value) return;

  const actionTexts = {
    EXECUTE: detailType.value === "dispute" ? "通过申诉" : "通过举报",
    REJECT: detailType.value === "dispute" ? "驳回申诉" : "驳回举报",
  };

  confirmAction.value = {
    type: detailType.value,
    item: selectedItem.value,
    decision,
    action: actionTexts[decision],
  };
  showConfirmModal.value = true;
}

async function handleAdjudicate() {
  if (!confirmAction.value) return;

  const { type, item, decision } = confirmAction.value;

  try {
    if (type === "dispute") {
      await adjudicateDispute(item.disputeId, decision, "");
    } else {
      await adjudicateReport(item.reportId, decision, "");
    }

    toast("操作成功", "success");
    showConfirmModal.value = false;
    confirmAction.value = null;
    closeDetail();
    await fetchData();
  } catch (err) {
    toast("操作失败", "error");
    showConfirmModal.value = false;
  }
}

function cancelConfirm() {
  showConfirmModal.value = false;
  confirmAction.value = null;
}

// ===== 合并列表 =====
const allItems = computed(() => {
  const items = [
    ...disputes.value.map((d) => ({ ...d, itemType: "dispute" })),
    ...reports.value.map((r) => ({ ...r, itemType: "report" })),
  ];
  // 按时间倒序
  return items.sort((a, b) => {
    const timeA = new Date(a.createdDate);
    const timeB = new Date(b.createdDate);
    return timeB - timeA;
  });
});

// ===== 生命周期 =====
onMounted(() => {
  fetchData();
});
</script>

<template>
  <div class="dispute-management">
    <!-- 搜索框 -->
    <div class="search-section">
      <div class="search-box">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="按申诉/举报ID或相关内容ID搜索..."
          class="search-input"
          @keyup.enter="handleSearch"
        />
        <button class="search-btn" @click="handleSearch"><Search size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 搜索</button>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <p>加载中...</p>
    </div>

    <!-- 错误状态 -->
    <div v-else-if="error" class="error-state">
      <p>{{ error }}</p>
      <button @click="fetchData" class="primary-button">重试</button>
    </div>

    <!-- 列表 -->
    <div v-else class="items-list">
      <div v-if="allItems.length === 0" class="empty-state">
        <p>暂无待处理的申诉/举报</p>
      </div>

      <div
        v-for="item in allItems"
        :key="item.itemType + (item.disputeId || item.reportId)"
        class="item-card"
      >
        <!-- 类型徽章 -->
        <div
          :class="[
            'item-badge',
            item.itemType === 'dispute' ? 'badge-dispute' : 'badge-report',
          ]"
        >
          <template v-if="item.itemType === 'dispute'">
            <BalanceTwo size="14" style="vertical-align: middle; transform: translateY(2.5px)" />
            申诉
          </template>
          <template v-else>
            <Caution
              theme="outline"
              size="14"
              style="vertical-align: middle; transform: translateY(2.5px)"
            />
            举报
          </template>
        </div>

        <!-- 申诉人/举报人信息 -->
        <div class="item-header">
          <div class="author-info">
            <div class="author-avatar">
              {{
                item.reporterName?.slice(0, 1) ||
                item.initiatorId?.slice(-2) ||
                "👤"
              }}
            </div>
            <div class="author-details">
              <span class="author-name">
                {{ item.reporterName || item.title }}
              </span>
              <span class="item-time">
                {{ new Date(item.createdDate).toLocaleDateString() }}
              </span>
            </div>
          </div>
        </div>

        <!-- 内容预览 -->
        <div class="item-preview">
          <p v-if="item.itemType === 'dispute'">
            <strong>标题：</strong>{{ item.title }}
          </p>
          <p v-else><strong>理由：</strong>{{ item.reason }}</p>
        </div>

        <!-- 操作按钮 -->
        <div class="item-actions">
          <button class="btn-detail" @click="openDetail(item, item.itemType)">
            查看详情
          </button>
        </div>
      </div>
    </div>

    <!-- 详情弹窗 -->
    <div
      v-if="showDetailModal && selectedItem"
      class="modal-overlay"
      @click="closeDetail"
    >
      <div class="modal-content" @click.stop>
        <!-- 申诉详情 -->
        <template v-if="detailType === 'dispute'">
          <div class="modal-header">
            <h3>申诉详情</h3>
            <button class="close-btn" @click="closeDetail">✕</button>
          </div>

          <div class="modal-body">
            <div class="detail-section">
              <h4>申诉信息</h4>
              <div class="detail-item">
                <label>申诉标题</label>
                <p>{{ selectedItem.title }}</p>
              </div>
              <div class="detail-item">
                <label>申诉描述</label>
                <p>{{ selectedItem.description }}</p>
              </div>
            </div>

            <div class="detail-section">
              <h4>投票结果</h4>
              <div class="vote-stats">
                <div class="vote-item">
                  <span class="vote-label">赞同申诉人</span>
                  <span class="vote-count"
                    >{{ selectedItem.agreementVotes || 0 }} 票</span
                  >
                </div>
                <div class="vote-item">
                  <span class="vote-label">支持被申诉人</span>
                  <span class="vote-count"
                    >{{ selectedItem.disagreementVotes || 0 }} 票</span
                  >
                </div>
              </div>
            </div>
          </div>

          <div class="modal-separator"></div>

          <div class="modal-actions">
            <button class="btn-reject" @click="showAdjudicateConfirm('REJECT')">
              驳回申诉
            </button>
            <button
              class="btn-approve"
              @click="showAdjudicateConfirm('EXECUTE')"
            >
              通过申诉
            </button>
          </div>
        </template>

        <!-- 举报详情 -->
        <template v-else>
          <div class="modal-header">
            <h3>举报详情</h3>
            <button class="close-btn" @click="closeDetail">✕</button>
          </div>

          <div class="modal-body">
            <div class="detail-section">
              <h4>举报信息</h4>
              <div class="detail-item">
                <label>举报理由</label>
                <p>{{ selectedItem.reason }}</p>
              </div>
              <div class="detail-item">
                <label>举报证据</label>
                <img
                  v-if="selectedItem.evidence"
                  :src="selectedItem.evidence"
                  class="evidence-image"
                  alt="证据"
                />
                <p v-else class="no-evidence">暂无证据</p>
              </div>
            </div>
          </div>

          <div class="modal-separator"></div>

          <div class="modal-actions">
            <button class="btn-reject" @click="showAdjudicateConfirm('REJECT')">
              驳回举报
            </button>
            <button
              class="btn-approve"
              @click="showAdjudicateConfirm('EXECUTE')"
            >
              通过举报
            </button>
          </div>
        </template>
      </div>
    </div>

    <!-- 确认对话框 -->
    <div
      v-if="showConfirmModal && confirmAction"
      class="confirm-overlay"
      @click="cancelConfirm"
    >
      <div class="confirm-content" @click.stop>
        <p>你确定要{{ confirmAction.action }}吗？</p>
        <div class="confirm-buttons">
          <button class="btn-cancel" @click="cancelConfirm">取消</button>
          <button class="btn-confirm" @click="handleAdjudicate">确认</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dispute-management {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 搜索框 */
.search-section {
  padding: 20px;
  background: var(--bg-secondary);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.search-box {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  flex: 1;
  padding: 12px 16px;
  border: 2px solid var(--line-default);
  border-radius: 8px;
  font-size: 0.95rem;
  outline: none;
  transition: all 0.3s;
}

.search-input:focus {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px var(--color-primary-soft);
}

.search-btn {
  padding: 12px 24px;
  background: var(--color-primary);
  color: white;
  border: none;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
  white-space: nowrap;
}

.search-btn:hover {
  background: var(--color-primary-dark);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

/* 状态显示 */
.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 300px;
  gap: 16px;
  padding: 40px 20px;
  text-align: center;
}

/* 列表 */
.items-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  color: var(--color-text-soft);
  background: var(--bg-secondary);
  border-radius: 12px;
}

/* 项目卡片 */
.item-card {
  position: relative;
  background: white;
  border: 1px solid var(--line-soft);
  border-radius: 12px;
  padding: 20px;
  transition: all 0.3s;
  cursor: pointer;
}

.item-card:hover {
  border-color: var(--color-primary-soft);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}

.item-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  font-size: 0.8rem;
  padding: 6px 12px;
  border-radius: 6px;
  font-weight: 600;
  white-space: nowrap;
}

.badge-dispute {
  background: rgba(0, 150, 136, 0.1);
  color: #009688;
}

.badge-report {
  background: rgba(255, 77, 79, 0.1);
  color: #ff4d4f;
}

.item-header {
  margin-bottom: 16px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.author-avatar {
  width: 40px;
  height: 40px;
  background: var(--color-primary);
  color: white;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  flex-shrink: 0;
}

.author-details {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}

.author-name {
  font-weight: 600;
  color: var(--color-text);
}

.item-time {
  font-size: 0.85rem;
  color: var(--color-text-soft);
}

.item-preview {
  margin-bottom: 16px;
  padding: 12px;
  background: var(--bg-soft);
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--color-text);
  line-height: 1.5;
}

.item-preview p {
  margin: 0;
}

.item-preview strong {
  color: var(--color-text);
}

.item-actions {
  display: flex;
  justify-content: flex-end;
}

.btn-detail {
  padding: 8px 16px;
  background: var(--color-primary);
  color: white;
  border: none;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  font-size: 0.85rem;
  transition: all 0.3s;
}

.btn-detail:hover {
  background: var(--color-primary-dark);
  transform: translateY(-2px);
}

/* 模态框 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  padding: 20px;
}

.modal-content {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  max-width: 600px;
  width: 100%;
  max-height: 90vh;
  overflow-y: auto;
  animation: slideIn 0.3s ease-out;
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateY(-30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px;
  border-bottom: 1px solid var(--line-default);
}

.modal-header h3 {
  margin: 0;
  font-size: 1.2rem;
  color: var(--color-text);
}

.close-btn {
  background: transparent;
  border: none;
  font-size: 1.5rem;
  color: var(--color-text-soft);
  cursor: pointer;
  transition: color 0.3s;
}

.close-btn:hover {
  color: var(--color-text);
}

.modal-body {
  padding: 20px;
}

.detail-section {
  margin-bottom: 20px;
}

.detail-section h4 {
  margin: 0 0 12px;
  font-size: 0.95rem;
  color: var(--color-primary);
  font-weight: 700;
}

.detail-item {
  margin-bottom: 12px;
}

.detail-item label {
  display: block;
  font-size: 0.85rem;
  color: var(--color-text-soft);
  margin-bottom: 6px;
  font-weight: 600;
}

.detail-item p {
  margin: 0;
  color: var(--color-text);
  line-height: 1.5;
}

.evidence-image {
  max-width: 100%;
  height: auto;
  border-radius: 8px;
  margin-top: 8px;
}

.no-evidence {
  color: var(--color-text-soft);
  font-style: italic;
}

.vote-stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.vote-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  background: var(--bg-soft);
  border-radius: 8px;
}

.vote-label {
  font-size: 0.85rem;
  color: var(--color-text-soft);
}

.vote-count {
  font-size: 1.3rem;
  font-weight: 700;
  color: var(--color-primary);
}

.modal-separator {
  height: 1px;
  background: var(--line-default);
}

.modal-actions {
  display: flex;
  gap: 12px;
  padding: 20px;
  background: var(--bg-soft);
}

.btn-reject,
.btn-approve {
  flex: 1;
  padding: 12px 20px;
  border: none;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
  font-size: 0.95rem;
  transition: all 0.3s;
}

.btn-reject {
  background: rgba(255, 77, 79, 0.1);
  color: #ff4d4f;
}

.btn-reject:hover {
  background: rgba(255, 77, 79, 0.2);
}

.btn-approve {
  background: rgba(82, 196, 26, 0.1);
  color: #52c41a;
}

.btn-approve:hover {
  background: rgba(82, 196, 26, 0.2);
}

/* 确认弹窗 */
.confirm-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 3000;
}

.confirm-content {
  background: white;
  border-radius: 12px;
  padding: 24px;
  max-width: 400px;
  text-align: center;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}

.confirm-content p {
  margin: 0 0 20px;
  font-size: 1rem;
  color: var(--color-text);
}

.confirm-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.btn-cancel,
.btn-confirm {
  padding: 10px 24px;
  border: none;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-cancel {
  background: var(--bg-soft);
  color: var(--color-text);
}

.btn-cancel:hover {
  background: var(--line-default);
}

.btn-confirm {
  background: var(--color-primary);
  color: white;
}

.btn-confirm:hover {
  background: var(--color-primary-dark);
}

@media (max-width: 768px) {
  .search-box {
    flex-direction: column;
  }

  .search-input,
  .search-btn {
    width: 100%;
  }

  .modal-content {
    max-width: 90vw;
  }

  .vote-stats {
    grid-template-columns: 1fr;
  }
}
</style>
