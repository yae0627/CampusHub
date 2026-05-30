/**
 * 校区转换工具
 * 处理前端中文校区名与后端英文枚举值的互相转换
 */

// 中文校区名到英文枚举值的映射
const CAMPUS_MAP = {
  "鼓楼校区": "GULOU",
  "浦口校区": "PUKOU",
  "仙林校区": "XIANLIN",
  "苏州校区": "SUZHOU",
};

// 英文枚举值到中文校区名的反向映射
const CAMPUS_REVERSE_MAP = Object.entries(CAMPUS_MAP).reduce(
  (acc, [chinese, english]) => {
    acc[english] = chinese;
    return acc;
  },
  {}
);

/**
 * 将前端中文校区名转换为后端英文枚举值
 * @param {string} chineseCampus - 中文校区名（如"鼓楼校区"）
 * @returns {string} 英文枚举值（如"GULOU"）
 */
export function toEnglishCampus(chineseCampus) {
  if (!chineseCampus) {
    return null;
  }
  const result = CAMPUS_MAP[chineseCampus];
  if (!result) {
    console.warn(`Unknown campus: ${chineseCampus}, using raw value`);
    return chineseCampus;
  }
  return result;
}

/**
 * 将后端英文枚举值转换为前端中文校区名
 * @param {string} englishCampus - 英文枚举值（如"GULOU"）
 * @returns {string} 中文校区名（如"鼓楼校区"）
 */
export function toChineseCampus(englishCampus) {
  if (!englishCampus) {
    return null;
  }
  const result = CAMPUS_REVERSE_MAP[englishCampus];
  if (!result) {
    console.warn(`Unknown campus: ${englishCampus}, using raw value`);
    return englishCampus;
  }
  return result;
}

/**
 * 获取所有中文校区选项
 * @returns {string[]} 校区选项数组
 */
export function getCampusOptions() {
  return Object.keys(CAMPUS_MAP);
}

/**
 * 获取所有英文校区枚举值
 * @returns {string[]} 英文枚举值数组
 */
export function getEnglishCampusValues() {
  return Object.values(CAMPUS_MAP);
}
