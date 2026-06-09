const STATUS_MAP = {
  NORMAL: "正常",
  BANNED: "已封禁",
  RESTRICTED: "已限制",
};

const STATUS_MAP_LOWER = {
  normal: "正常",
  banned: "已封禁",
  restricted: "已限制",
};

export function toChineseStatus(status) {
  if (!status) return "未知";
  return STATUS_MAP[status] || STATUS_MAP_LOWER[status] || status;
}
