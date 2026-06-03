import { reactive, ref } from "vue";
import {
  updateProfile as updateProfileApi,
  changePassword as changePasswordApi,
  deactivateAccount as deactivateAccountApi,
} from "../services/userApi";
import { useAuth } from "./useAuth";
import { toEnglishCampus } from "../utils/campusConverter";

export function useProfile() {
  const { userProfile, syncUserState } = useAuth();
  const submitLocked = ref(false);
  const feedback = reactive({ type: "", text: "" });

  function showFeedback(type, text) {
    feedback.type = type;
    feedback.text = text;
  }

  function clearFeedback() {
    feedback.type = "";
    feedback.text = "";
  }

  async function updateProfile(data) {
    submitLocked.value = true;
    try {
      const payload = { ...data, campus: toEnglishCampus(data.campus) };
      await updateProfileApi(payload);
      syncUserState();
      showFeedback("success", "个人资料已保存");
      return true;
    } catch (err) {
      showFeedback("error", err.message || "更新失败");
      return false;
    } finally {
      submitLocked.value = false;
    }
  }

  async function changePassword(data) {
    submitLocked.value = true;
    try {
      await changePasswordApi(data);
      showFeedback("success", "密码修改成功");
      return true;
    } catch (err) {
      showFeedback("error", err.message || "密码修改失败");
      return false;
    } finally {
      submitLocked.value = false;
    }
  }

  async function deactivateAccount() {
    submitLocked.value = true;
    try {
      await deactivateAccountApi();
      return true;
    } catch (err) {
      showFeedback("error", err.message || "注销失败");
      return false;
    } finally {
      submitLocked.value = false;
    }
  }

  return {
    userProfile,
    submitLocked,
    feedback,
    showFeedback,
    clearFeedback,
    updateProfile,
    changePassword,
    deactivateAccount,
  };
}
