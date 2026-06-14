import { ref, computed } from "vue";
import {
  getOrderDetail,
  completeOrder as completeOrderApi,
  cancelOrder as cancelOrderApi,
} from "../services/orderApi";
import { createReview, getOrderReviews } from "../services/reviewApi";
import { getCurrentUser } from "../services/httpClient";

export function useOrderOperations() {
  const orderDetail = ref(null);
  const orderReviews = ref([]);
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

  return {
    orderDetail,
    orderReviews,
    loading,
    error,
    submitLocked,
    status,
    statusClass,
    isOrderParty,
    canAccessOrder,
    accessDenialReason,
    fetchOrderDetail,
    applyCancel,
    completeOrderAction,
    submitReview,
  };
}
