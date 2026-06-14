import { ref, watch, computed } from "vue";
import { useRouter } from "vue-router";
import { createDemand, createInformation } from "../services/contentApi";
import { toEnglishCampus } from "../utils/campusConverter";

export function usePublish() {
  const router = useRouter();

  const publishType = ref("demand");
  const title = ref("");
  const content = ref("");
  const reward = ref("");
  const location = ref("");
  const deadline = ref("");
  const selectedCampus = ref("");
  const selectedTags = ref([]);
  const needApproval = ref(true);

  const imageIds = ref([]);
  const loading = ref(false);
  const error = ref("");
  const feedback = ref("");

  const demandTags = ["跑腿", "失物招领", "二手交易"];
  const informationTags = ["学习资料", "校园资讯", "活动通知"];

  const DEMAND_TAG_MAP = {
    跑腿: "HELP_ERRAND",
    失物招领: "LOST_FOUND",
    二手交易: "SECOND_HAND_TRADE",
  };

  const INFO_TAG_MAP = {
    学习资料: "LEARNING_MATERIAL",
    校园资讯: "CAMPUS_NEWS",
    活动通知: "ACTIVITY_NOTICE",
  };

  function convertTags(tags, type) {
    const map = type === "demand" ? DEMAND_TAG_MAP : INFO_TAG_MAP;
    return tags.map((t) => map[t] || t);
  }

  const currentTagOptions = computed(() => {
    return publishType.value === "demand" ? demandTags : informationTags;
  });

  watch(publishType, () => {
    selectedTags.value = [];
  });

  function toggleTag(tag) {
    const index = selectedTags.value.indexOf(tag);
    if (index > -1) {
      selectedTags.value.splice(index, 1);
    } else {
      selectedTags.value.push(tag);
    }
  }

  function validate() {
    if (!title.value.trim()) {
      error.value = "请填写标题";
      return false;
    }
    if (!content.value.trim()) {
      error.value = "请填写内容描述";
      return false;
    }

    if (publishType.value === "demand") {
      if (!selectedCampus.value) {
        error.value = "请选择校区";
        return false;
      }
      if (!location.value.trim()) {
        error.value = "请填写详细地点";
        return false;
      }
      if (!deadline.value) {
        error.value = "请选择截止日期";
        return false;
      }
      const rewardStr = String(reward.value);
      if (!rewardStr.trim()) {
        error.value = "请填写报酬";
        return false;
      }
    }
    error.value = "";
    return true;
  }

  async function submit() {
    if (!validate()) return;

    try {
      loading.value = true;
      error.value = "";

      const basePayload = {
        title: title.value.trim(),
        description: content.value.trim(),
        tags: convertTags(selectedTags.value, publishType.value),
        imageIds: imageIds.value,
      };

      if (publishType.value === "demand") {
        await createDemand({
          ...basePayload,
          location: location.value.trim(),
          campus: toEnglishCampus(selectedCampus.value),
          deadline: deadline.value + "T23:59:59",
          reward: Number(reward.value) || 0,
          isNeedAgree: needApproval.value,
        });
      } else {
        await createInformation(basePayload);
      }

      feedback.value = `发布成功！${publishType.value === "demand" ? "需求" : "咨询"}《${title.value.trim()}制胜》`;

      setTimeout(() => {
        router.push("/home");
      }, 2000);

      return true;
    } catch (err) {
      error.value = err.message || "发布失败，请重试";
      return false;
    } finally {
      loading.value = false;
    }
  }

  return {
    publishType,
    title,
    content,
    reward,
    location,
    deadline,
    selectedCampus,
    selectedTags,
    needApproval,
    imageIds,
    loading,
    error,
    feedback,
    currentTagOptions,
    toggleTag,
    submit,
  };
}
