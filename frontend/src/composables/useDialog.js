import { ref, reactive } from "vue";

const toasts = reactive([]);
let toastId = 0;

const confirmState = reactive({
  visible: false,
  title: "",
  message: "",
  confirmText: "确定",
  cancelText: "取消",
  danger: false,
  resolve: null,
});

export function useDialog() {
  function toast(message, type = "info") {
    const id = ++toastId;
    toasts.push({ id, message, type });
    setTimeout(() => {
      const idx = toasts.findIndex((t) => t.id === id);
      if (idx !== -1) toasts.splice(idx, 1);
    }, 3000);
  }

  function confirm(message, { title = "确认操作", confirmText = "确定", cancelText = "取消", danger = false } = {}) {
    return new Promise((resolve) => {
      Object.assign(confirmState, {
        visible: true,
        title,
        message,
        confirmText,
        cancelText,
        danger,
        resolve,
      });
    });
  }

  function closeConfirm(accepted) {
    confirmState.visible = false;
    if (confirmState.resolve) {
      confirmState.resolve(accepted);
      confirmState.resolve = null;
    }
  }

  return { toasts, confirmState, toast, confirm, closeConfirm };
}
