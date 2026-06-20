import { ref, onMounted, computed, reactive } from "vue";
import { useRoute } from "vue-router";
import { disputeApi } from "../services/disputeApi";
import { getCurrentUser } from "../services/httpClient";
import { getUserCredit } from "../services/creditApi";

export function useDisputeDetail() {
  const route = useRoute();
  const disputeId = route.params.id;
  const user = getCurrentUser();

  const dispute = ref(null);
  const loading = ref(true);
  const error = ref(null);
  const userCredit = ref(null);

  // 投票状态
  const hasVoted = ref(false);
  const voteLoading = ref(false);
  const userVoteChoice = ref(null); // 'SUPPORT' | 'OPPOSE'
  const revokeLoading = ref(false);

  // 反馈消息
  const feedback = reactive({ type: "", text: "" });

  const showFeedback = (type, text) => {
    feedback.type = type;
    feedback.text = text;
  };

  const clearFeedback = () => {
    feedback.type = "";
    feedback.text = "";
  };

  const fetchDispute = async () => {
    loading.value = true;
    error.value = null;
    try {
      const response = await disputeApi.getDisputeDetail(disputeId);
      dispute.value = response?.data || response;

      // 更新投票状态（myVote 为 "SUPPORT" / "OPPOSE" / null）
      if (dispute.value.myVote) {
        hasVoted.value = true;
        userVoteChoice.value = dispute.value.myVote;
      } else {
        hasVoted.value = false;
        userVoteChoice.value = null;
      }

      // 平行获取当前用户信用
      if (user) {
        const creditRes = await getUserCredit(user.userId);
        userCredit.value = creditRes?.data || creditRes;
      }
    } catch (err) {
      error.value = err.message || "获取详情失败";
    } finally {
      loading.value = false;
    }
  };

  const castVote = async (type) => {
    if (voteLoading.value || hasVoted.value) return;
    voteLoading.value = true;
    clearFeedback();
    try {
      await disputeApi.voteDispute(disputeId, { type });
      hasVoted.value = true;
      userVoteChoice.value = type; // 记录投票选择
      showFeedback("success", "投票成功");
      // 重新拉取数据以更新票数
      const updated = await disputeApi.getDisputeDetail(disputeId);
      dispute.value = updated?.data || updated;
    } catch (err) {
      showFeedback("error", err.message || "投票失败");
    } finally {
      voteLoading.value = false;
    }
  };

  const revokeVote = async () => {
    if (revokeLoading.value || !hasVoted.value) return;
    revokeLoading.value = true;
    clearFeedback();
    try {
      await disputeApi.revokeVote(disputeId);
      hasVoted.value = false;
      userVoteChoice.value = null;
      showFeedback("success", "已撤销投票，可重新投票");
      // 重新拉取数据以更新票数
      const updated = await disputeApi.getDisputeDetail(disputeId);
      dispute.value = updated?.data || updated;
    } catch (err) {
      showFeedback("error", err.message || "撤销失败");
    } finally {
      revokeLoading.value = false;
    }
  };

  const reconcileLoading = ref(false);
  const withdrawLoading = ref(false);

  const reconcileDispute = async () => {
    if (reconcileLoading.value) return;
    reconcileLoading.value = true;
    clearFeedback();
    try {
      await disputeApi.reconcileDispute(disputeId);
      showFeedback("success", "纠纷已和解");
      const updated = await disputeApi.getDisputeDetail(disputeId);
      dispute.value = updated?.data || updated;
    } catch (err) {
      showFeedback("error", err.message || "和解失败");
    } finally {
      reconcileLoading.value = false;
    }
  };

  const withdrawDispute = async () => {
    if (withdrawLoading.value) return;
    withdrawLoading.value = true;
    clearFeedback();
    try {
      await disputeApi.withdrawDispute(disputeId);
      showFeedback("success", "纠纷已撤回");
      const updated = await disputeApi.getDisputeDetail(disputeId);
      dispute.value = updated?.data || updated;
    } catch (err) {
      showFeedback("error", err.message || "撤回失败");
    } finally {
      withdrawLoading.value = false;
    }
  };

  // 是否投诉方
  const isComplainant = computed(() => {
    if (!user || !dispute.value) return false;
    return user.userId === dispute.value.complainantId;
  });

  // 权限计算
  const canVote = computed(() => {
    if (!user || !dispute.value || !userCredit.value) return false;
    // 1. 不能是当事人
    const isParty =
      user.userId === dispute.value.complainantId ||
      user.userId === dispute.value.respondentId;
    if (isParty) return false;
    // 2. 必须是高信用用户 (>= 90)
    if (userCredit.value.score < 90) return false;
    // 3. 必须在投票中
    if (dispute.value.status !== "OPEN") return false;

    return true;
  });

  const voteReason = computed(() => {
    if (!user) return "登录后可参与投票";
    if (!dispute.value) return "";
    const isParty =
      user.userId === dispute.value.complainantId ||
      user.userId === dispute.value.respondentId;
    if (isParty) return "当事人无法参与投票";
    if (userCredit.value?.score < 90) return "您当前不是优质用户，无法参与投票";
    if (dispute.value.status !== "OPEN") return "当前投票已结束";
    return "";
  });

  onMounted(fetchDispute);

  return {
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
    showFeedback,
    clearFeedback,
  };
}
