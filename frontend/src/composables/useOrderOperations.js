import { ref, computed } from "vue";
import {
  getOrderDetail,
  completeOrder as completeOrderApi,
  cancelOrder as cancelOrderApi,
  revokeComplete as revokeCompleteApi,
  revokeCancel as revokeCancelApi,
} from "../services/orderApi";
import { createReview, updateReview, deleteReview, getOrderReviews } from "../services/reviewApi";
import { disputeApi } from "../services/disputeApi";
import { getCurrentUser } from "../services/httpClient";

function computeRemainingTime(pendingReviewDate) {
  if (!pendingReviewDate) return null;
  const now = new Date();
  const deadline = new Date(new Date(pendingReviewDate).getTime() + 48 * 60 * 60 * 1000);
  const diff = deadline.getTime() - now.getTime();
  if (diff <= 0) return { expired: true, text: "已截止" };
  const totalHours = Math.floor(diff / (1000 * 60 * 60));
  const days = Math.floor(totalHours / 24);
  const hours = totalHours % 24;
  return { expired: false, days, hours, totalHours, deadline, text: days > 0 ? `${days}天${hours}小时` : `${hours}小时` };
}

export function useOrderOperations() {
  const orderDetail = ref(null);
  const orderReviews = ref([]);
  const existingDispute = ref(null);
  const loading = ref(true);
  const error = ref(null);
  const submitLocked = ref(false);

  const ORDER_STATUS_MAP = {
    IN_PROGRESS: "进行中",
    PENDING_REVIEW: "待评价",
    COMPLETED: "已完成",
    CANCELED: "已取消",
    IN_DISPUTE: "纠纷中",
  };

  const status = computed(() => {
    const raw = orderDetail.value?.status;
    return ORDER_STATUS_MAP[raw] || raw || "进行中";
  });

  const statusClass = computed(() => {
    const map = {
      进行中: "badge--run",
      待评价: "badge--wait",
      已完成: "badge--done",
      已取消: "badge--cancel",
      纠纷中: "badge--cancel",
    };
    return map[status.value] || "";
  });

  const reviewRemaining = computed(() => {
    if (!orderDetail.value?.pendingReviewDate) return null;
    return computeRemainingTime(orderDetail.value.pendingReviewDate);
  });

  const hasReviewed = computed(() => {
    if (!orderDetail.value || !getCurrentUser()) return false;
    return orderDetail.value.myReviewed === true;
  });

  const needsReview = computed(() => {
    return orderDetail.value?.status === "PENDING_REVIEW" && !hasReviewed.value;
  });

  // 权限检查：是否是订单双方
  const isOrderParty = computed(() => {
    const user = getCurrentUser();
    if (!orderDetail.value || !user) return false;
    return (
      user.userId === orderDetail.value.publisherId ||
      user.userId === orderDetail.value.takerId
    );
  });

  // 权限检查：是否可以访问此订单
  const canAccessOrder = computed(() => {
    // 订单双方始终可以访问
    if (isOrderParty.value) return true;

    // 非双方用户只能在订单处于纠纷状态时访问（因为纠纷需要公开仲裁）
    const disputeStatuses = ["已取消", "纠纷中", "发起纠纷"];
    return disputeStatuses.includes(status.value);
  });

  // 权限提示消息
  const accessDenialReason = computed(() => {
    if (canAccessOrder.value) return null;
    return "只有订单双方可以查看此订单的详情";
  });

  async function fetchOrderDetail(id) {
    try {
      loading.value = true;
      error.value = null;
      const response = await getOrderDetail(id);
      orderDetail.value = response.data;

      const revResponse = await getOrderReviews(id);
      orderReviews.value = revResponse.data || [];

      await checkExistingDispute();
    } catch (err) {
      error.value = err.message || "加载失败";
      throw err;
    } finally {
      loading.value = false;
    }
  }

  async function applyCancel() {
    if (!orderDetail.value) return;
    try {
      submitLocked.value = true;
      await cancelOrderApi(orderDetail.value.orderId);
      orderDetail.value.myCancel = true;
      if (orderDetail.value.peerCancel) {
        orderDetail.value.status = "CANCELED";
      }
      return true;
    } catch (err) {
      console.error("取消订单失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function completeOrderAction() {
    if (!orderDetail.value) return;
    try {
      submitLocked.value = true;
      await completeOrderApi(orderDetail.value.orderId);
      orderDetail.value.myComplete = true;
      if (orderDetail.value.peerComplete) {
        orderDetail.value.status = "PENDING_REVIEW";
      }
      return true;
    } catch (err) {
      console.error("完成订单失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function submitReview(reviewData) {
    if (!orderDetail.value) return;
    try {
      submitLocked.value = true;
      await createReview({
        orderId: orderDetail.value.orderId,
        ...reviewData,
      });
      await fetchOrderDetail(orderDetail.value.orderId);
      return true;
    } catch (err) {
      console.error("提交评价失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function checkExistingDispute() {
    if (!orderDetail.value) return;
    try {
      const res = await disputeApi.getOrderByOrder(orderDetail.value.orderId);
      existingDispute.value = res?.data || null;
    } catch {
      existingDispute.value = null;
    }
  }

  async function createDisputeAction(reason) {
    if (!orderDetail.value || !reason.trim()) return;
    try {
      submitLocked.value = true;
      await disputeApi.createDispute({
        orderId: orderDetail.value.orderId,
        reason: reason.trim(),
      });
      await fetchOrderDetail(orderDetail.value.orderId);
      await checkExistingDispute();
      return true;
    } catch (err) {
      console.error("发起纠纷失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function revokeCompleteAction() {
    if (!orderDetail.value) return;
    try {
      submitLocked.value = true;
      await revokeCompleteApi(orderDetail.value.orderId);
      await fetchOrderDetail(orderDetail.value.orderId);
      return true;
    } catch (err) {
      console.error("撤销完成确认失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function revokeCancelAction() {
    if (!orderDetail.value) return;
    try {
      submitLocked.value = true;
      await revokeCancelApi(orderDetail.value.orderId);
      await fetchOrderDetail(orderDetail.value.orderId);
      return true;
    } catch (err) {
      console.error("撤销取消申请失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function updateReviewAction(reviewId, data) {
    try {
      submitLocked.value = true;
      await updateReview(reviewId, data);
      await fetchOrderDetail(orderDetail.value.orderId);
      return true;
    } catch (err) {
      console.error("更新评价失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  async function deleteReviewAction(reviewId) {
    try {
      submitLocked.value = true;
      await deleteReview(reviewId);
      await fetchOrderDetail(orderDetail.value.orderId);
      return true;
    } catch (err) {
      console.error("删除评价失败:", err);
      throw err;
    } finally {
      submitLocked.value = false;
    }
  }

  return {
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
    reviewRemaining,
    hasReviewed,
    needsReview,
    fetchOrderDetail,
    checkExistingDispute,
    applyCancel,
    completeOrderAction,
    submitReview,
    createDisputeAction,
    revokeCompleteAction,
    revokeCancelAction,
    updateReviewAction,
    deleteReviewAction,
  };
}
