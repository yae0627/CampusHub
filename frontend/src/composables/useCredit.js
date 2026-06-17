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
    if (score >= 90) return { text: "优质用户", color: "var(--success)" };
    if (score < 60) return { text: "受限用户", color: "var(--error)" };
    return { text: "普通用户", color: "var(--color-primary)" };
  });

  /** 分数百分比 (0-100) 用于圆环 */
  const scorePercent = computed(() => creditInfo.value.creditScore);

  /** 圆环颜色 */
  const gaugeColor = computed(() => {
    const s = creditInfo.value.creditScore;
    if (s >= 90) return "#22c55e";
    if (s >= 75) return "#3b82f6";
    if (s >= 60) return "#f59e0b";
    return "#ef4444";
  });

  /** 下一等级信息 */
  const nextLevel = computed(() => {
    const s = creditInfo.value.creditScore;
    if (s >= 90) return { name: "已满", remain: 0, color: "#22c55e" };
    if (s >= 60) return { name: "优质用户", remain: Math.max(0, 90 - s), color: "#22c55e" };
    return { name: "普通用户", remain: Math.max(0, 60 - s), color: "#3b82f6" };
  });

  /** 等级标签样式 */
  const levelTag = computed(() => {
    const s = creditInfo.value.creditScore;
    if (s >= 90) return { text: "优质", bg: "linear-gradient(135deg, #22c55e, #16a34a)", color: "#fff" };
    if (s >= 60) return { text: "普通", bg: "linear-gradient(135deg, #3b82f6, #2563eb)", color: "#fff" };
    return { text: "受限", bg: "linear-gradient(135deg, #ef4444, #dc2626)", color: "#fff" };
  });

  /** 进度条分段 */
  const progressSegments = computed(() => {
    const s = creditInfo.value.creditScore;
    return [
      { label: "受限", range: [0, 60], color: "#ef4444", active: s < 60 },
      { label: "普通", range: [60, 90], color: "#3b82f6", active: s >= 60 && s < 90 },
      { label: "优质", range: [90, 100], color: "#22c55e", active: s >= 90 },
    ];
  });

  function formatCreditChangeReason(reason) {
    const reasonMap = {
      DAILY_LOGIN: "每日登录",
      ORDER_COMPLETED: "订单完成",
      ORDER_REVIEW: "订单互评",
      REVIEW_RATING: "订单互评",
      REVIEW_EXPIRED: "评价过期",
      ORDER_CANCELED: "订单取消",
      DISPUTE_WON: "纠纷胜诉",
      DISPUTE_LOST: "纠纷败诉",
      DISPUTE_ADJUDICATE_EXECUTED: "纠纷裁定",
      REPORT_ESTABLISHED: "举报成立",
      REPORT_ADJUDICATE_EXECUTED: "举报成立",
      REPORT_ADJUDICATE_REJECTED: "举报驳回",
      SYSTEM_ADJUSTMENT: "系统调整",
      ADMIN_UNBAN_CREDIT_RESET: "信用重置",
      ADMIN_PUNISH_CREDIT_RESET: "信用重置",
    };
    return reasonMap[reason] || reason;
  }

  /** 记录类型图标 */
  function recordIcon(reason) {
    if (!reason) return "●";
    if (reason.includes("REVIEW") || reason.includes("ORDER")) return "📝";
    if (reason.includes("DISPUTE")) return "⚖️";
    if (reason.includes("REPORT")) return "🚩";
    if (reason.includes("ADMIN")) return "🛡️";
    if (reason.includes("LOGIN")) return "📅";
    return "●";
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
          reason: r.reason,
          icon: recordIcon(r.reason),
          change: `${r.delta > 0 ? "+" : ""}${r.delta}`,
          positive: r.delta > 0,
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
    scorePercent,
    gaugeColor,
    nextLevel,
    levelTag,
    progressSegments,
    fetchCreditData,
  };
}
