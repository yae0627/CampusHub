import { ref, onMounted, watch, computed } from "vue";
import { disputeApi } from "../services/disputeApi";

export function useDisputes() {
  const activeTab = ref("all"); // 'all' | 'my'
  const displayStatus = ref("ongoing"); // 'ongoing' | 'ended'
  const searchKeyword = ref(""); // 搜索关键词
  const allDisputes = ref([]); // 所有纠纷数据（一次性获取）
  const loading = ref(false);
  const error = ref(null);

  // 获取初始数据
  const fetchDisputes = async () => {
    loading.value = true;
    error.value = null;
    try {
      // 一次性获取所有纠纷数据（不进行后端过滤）
      const response = await disputeApi.getDisputeList({
        scope: "all", // 获取全部数据
      });
      allDisputes.value = response?.data || [];
    } catch (err) {
      error.value = "无法加载纠纷列表，请稍后再试。";
      console.error(err);
    } finally {
      loading.value = false;
    }
  };

  // 前端计算属性：根据 activeTab、displayStatus、searchKeyword 进行过滤
  const disputes = computed(() => {
    let filtered = Array.isArray(allDisputes.value) ? allDisputes.value : [];

    // 根据 scope 筛选（我的纠纷 vs 全部纠纷）
    if (activeTab.value === "my") {
      // 获取当前用户信息（从 localStorage 或其他方式）
      const userStr = localStorage.getItem("campushub_user");
      const currentUser = userStr ? JSON.parse(userStr) : null;
      if (currentUser?.userId) {
        filtered = filtered.filter(
          (d) =>
            d.publisherId === currentUser.userId ||
            d.takerId === currentUser.userId,
        );
      }
    }

    // 根据显示状态筛选（进行中 vs 已结束）
    if (displayStatus.value === "ongoing") {
      // 进行中：显示未关闭的纠纷
      filtered = filtered.filter(
        (d) =>
          d.status !== "已关闭" &&
          d.status !== "已解决" &&
          d.status !== "已驳回",
      );
    } else if (displayStatus.value === "ended") {
      // 已结束：显示已关闭的纠纷
      filtered = filtered.filter(
        (d) =>
          d.status === "已关闭" ||
          d.status === "已解决" ||
          d.status === "已驳回",
      );
    }

    // 根据搜索关键词过滤
    if (searchKeyword.value.trim()) {
      const keyword = searchKeyword.value.trim().toLowerCase();
      filtered = filtered.filter((d) => {
        return (
          (d.title && d.title.toLowerCase().includes(keyword)) ||
          (d.description && d.description.toLowerCase().includes(keyword)) ||
          (d.demandTitle && d.demandTitle.toLowerCase().includes(keyword)) ||
          (d.disputeId && d.disputeId.toLowerCase().includes(keyword)) ||
          (d.orderId && d.orderId.toLowerCase().includes(keyword))
        );
      });
    }

    return filtered;
  });

  // 仅在初始化和 activeTab 改变时重新获取数据
  watch(activeTab, () => {
    // activeTab 改变时不需要重新获取，因为已经获取了全部数据
    // 这里可以留空或添加其他逻辑
  });

  onMounted(() => {
    fetchDisputes();
  });

  return {
    activeTab,
    displayStatus,
    searchKeyword,
    disputes,
    loading,
    error,
    refresh: fetchDisputes,
  };
}
