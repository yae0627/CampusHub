import { requestJson } from "./httpClient";

/**
 * 图片接口（ImageController）
 * - POST /api/images (上传)
 * - GET /api/images/{imageId} (查询)
 * - DELETE /api/images/{imageId} (删除)
 */

/**
 * 上传图片
 * @param {string} fileName 文件名称
 * @param {string} mimeType 文件 MIME 类型（如 image/png）
 * @param {number} size 文件大小（字节）
 * @param {string} base64Content Base64 编码的文件内容
 * @returns {Promise<any>} 返回 ImageItemResponse，包含 imageId 和 url
 */
export async function uploadImage(fileName, mimeType, size, base64Content) {
  return requestJson("/api/images", {
    method: "POST",
    auth: true,
    body: {
      fileName,
      mimeType,
      size,
      base64Content,
    },
  });
}

/**
 * 获取图片信息
 * @param {number|string} imageId 图片 ID
 * @returns {Promise<any>} 返回 ImageItemResponse
 */
export async function getImage(imageId) {
  return requestJson(`/api/images/${imageId}`, {
    method: "GET",
    auth: true,
  });
}

/**
 * 删除图片
 * @param {number|string} imageId 图片 ID
 * @returns {Promise<any>}
 */
export async function deleteImage(imageId) {
  return requestJson(`/api/images/${imageId}`, {
    method: "DELETE",
    auth: true,
  });
}
