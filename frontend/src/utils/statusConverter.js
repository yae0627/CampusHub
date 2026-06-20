const STATUS_MAP = {
  NORMAL: "正常",
  BANNED: "已封禁",
  LOCKED: "已限制",
  DEACTIVATED: "已注销",
  RESTRICTED: "已限制",
};

const STATUS_MAP_LOWER = {
  normal: "正常",
  banned: "已封禁",
  locked: "已限制",
  deactivated: "已注销",
  restricted: "已限制",
};

export function toChineseStatus(status) {
  if (!status) return "未知";
  return STATUS_MAP[status] || STATUS_MAP_LOWER[status] || status;
}

const DEMAND_STATUS_MAP = {
  OPEN: "接单中",
  IN_PROGRESS: "进行中",
  COMPLETED: "已完成",
  CANCELED: "已取消",
  EXPIRED: "已过期",
};

export function toChineseDemandStatus(status) {
  if (!status) return "";
  return DEMAND_STATUS_MAP[status] || status;
}
