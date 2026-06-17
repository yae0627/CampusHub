/**
 * 用户身份转换工具
 * 处理后端 Identity 枚举值（POOR/NORMAL/PREMIUM/ADMIN）与前端中文显示的互相转换
 */

const IDENTITY_MAP = {
  POOR: "黑名单用户",
  NORMAL: "普通用户",
  PREMIUM: "优质用户",
  ADMIN: "管理员",
};

/**
 * 将后端 Identity 枚举值转换为前端中文显示
 * @param {string} englishIdentity - 英文枚举值（如"POOR"）
 * @returns {string} 中文显示名（如"黑名单用户"）
 */
export function toChineseIdentity(englishIdentity) {
  if (!englishIdentity) {
    return null;
  }
  return IDENTITY_MAP[englishIdentity] || englishIdentity;
}
