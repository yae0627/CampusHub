import { ref, computed } from "vue";
import { getMyCredit, getUserCreditRecords } from "../services/creditApi";
import { useAuth } from "./useAuth";

export function useCredit() {
  const { userProfile } = useAuth();
  const loading = ref(false);
  const error = ref(null);
  const creditInfo = ref({
    creditScore: 0,
    level: "MEDIUM",
    violationCount: 0,
  });
  const records = ref([]);

  const role = computed(() => {
    const score = creditInfo.value.creditScore;
    if (score >= 90) {
      return { text: "优质用户", color: "var(--success)" };
    }
    if (score < 60) {
      return { text: "黑名单用户", color: "var(--error)" };
    }
    return { text: "普通用户", color: "var(--color-primary)" };
  });

  function formatCreditChangeReason(reason) {
    const reasonMap = {
      DAILY_LOGIN: "每日登录",
      ORDER_COMPLETED: "订单完成",
      ORDER_REVIEW: "订单互评",
      ORDER_CANCELED: "订单取消",
      DISPUTE_WON: "纠纷胜诉",
      DISPUTE_LOST: "纠纷败诉",
      REPORT_ESTABLISHED: "举报成立",
      SYSTEM_ADJUSTMENT: "系统调整",
    };
    return reasonMap[reason] || reason;
  }

  async function fetchCreditData() {
    try {
      loading.value = true;
      error.value = null;
      const userId = userProfile.userId;

      if (!userId) {
        throw new Error("请先登录");
      }

      const [info, recordsData] = await Promise.all([
        getMyCredit().catch(() => null),
        getUserCreditRecords(userId, { pageSize: 10 }).catch(() => null),
      ]);

      if (info) {
        const data = info.data || info;
        creditInfo.value = {
          creditScore: data.creditScore || 0,
          level: data.level || "MEDIUM",
          violationCount: data.violationCount || 0,
        };
      }

      const recordsResult = recordsData?.data || recordsData;
      if (recordsResult?.items) {
        records.value = recordsResult.items.map((r) => ({
          id: r.recordId,
          time:
            r.createdDate?.split("T")[0] ||
            new Date().toISOString().split("T")[0],
          title: formatCreditChangeReason(r.reason),
          change: `${r.delta > 0 ? "+" : ""}${r.delta}`,
        }));
      }
    } catch (err) {
      error.value = err.message || "获取信用信息失败";
    } finally {
      loading.value = false;
    }
  }

  return {
    loading,
    error,
    creditInfo,
    records,
    role,
    fetchCreditData,
  };
}
