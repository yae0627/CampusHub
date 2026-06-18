import { requestJson } from "./httpClient";

/**
 * 消息接口 (MessageController)
 * - GET /api/notifications
 * - PATCH /api/notifications/:notificationId/read
 * - PATCH /api/notifications/read-all
 * - GET /api/notifications/unread-count
 * - GET /api/conversations
 * - GET /api/conversations/:conversationId/messages
 * - POST /api/messages
 * - PATCH /api/messages/:messageId/read
 * - PATCH /api/conversations/:conversationId/read-all
 * - PATCH /api/messages/:messageId/recall
 * - DELETE /api/messages/:messageId
 * - GET /api/messages/unread-count
 */

/**
 * 获取系统通知列表
 * @param {{type?: string, isRead?: boolean}} options - 过滤选项
 * @returns {Promise<{data: Array}>}
 */
export async function getNotifications(options = {}) {
  const params = new URLSearchParams();
  if (options.type) params.append("type", options.type);
  if (options.isRead !== undefined) params.append("isRead", options.isRead);

  const url = params.toString()
    ? `/api/notifications?${params.toString()}`
    : "/api/notifications";
  return requestJson(url, {
    method: "GET",
    auth: true,
  });
}

/**
 * 标记通知已读
 * @param {string|number} notificationId - 通知ID
 * @returns {Promise<{data: Object}>}
 */
export async function markNotificationAsRead(notificationId) {
  return requestJson(`/api/notifications/${notificationId}/read`, {
    method: "PATCH",
    auth: true,
  });
}

/**
 * 标记全部通知已读
 * @returns {Promise<{data: Object}>}
 */
export async function markAllNotificationsAsRead() {
  return requestJson("/api/notifications/read-all", {
    method: "PATCH",
    auth: true,
  });
}

/**
 * 获取未读通知数量
 * @returns {Promise<{data: {unreadCount: number}}>}
 */
export async function getUnreadNotificationCount() {
  return requestJson("/api/notifications/unread-count", {
    method: "GET",
    auth: true,
  });
}

/**
 * 获取或创建与参与者的会话（不存在则自动创建）
 * @param {string|number} participantId - 参与者用户 ID
 * @returns {Promise<{data: Object}>}
 */
export async function getOrCreateConversation(participantId) {
  return requestJson("/api/conversations", {
    method: "POST",
    auth: true,
    body: { participantId },
  });
}

/**
 * 获取会话列表（私聊列表）
 * @param {{keyword?: string}} options - 搜索选项
 * @returns {Promise<{data: Array}>}
 */
export async function getConversations(options = {}) {
  const params = new URLSearchParams();
  if (options.keyword) params.append("keyword", options.keyword);

  const url = params.toString()
    ? `/api/conversations?${params.toString()}`
    : "/api/conversations";
  return requestJson(url, {
    method: "GET",
    auth: true,
  });
}

/**
 * 获取特定会话的消息列表（分页）
 * @param {string|number} conversationId - 会话ID
 * @param {{pageNum?: number, pageSize?: number}} options - 分页选项
 * @returns {Promise<{data: Object}>}
 */
export async function getConversationMessages(conversationId, options = {}) {
  const params = new URLSearchParams();
  if (options.pageNum) params.append("pageNum", options.pageNum);
  if (options.pageSize) params.append("pageSize", options.pageSize);

  const url = params.toString()
    ? `/api/conversations/${conversationId}/messages?${params.toString()}`
    : `/api/conversations/${conversationId}/messages`;

  return requestJson(url, {
    method: "GET",
    auth: true,
  });
}

/**
 * 发送消息
 * @param {string|number} participantId - 接收方用户ID
 * @param {string} content - 消息内容
 * @param {string} type - 消息类型 ('TEXT' | 'ORDER_NOTIFICATION' | 'CREDIT_NOTIFICATION' | 'SYSTEM_NOTIFICATION' | 'CONFLICT_NOTIFICATION' | 'IMAGE')
 * @param {Array<number>} imageIds - 图片ID列表
 * @returns {Promise<{data: Object}>}
 */
export async function sendMessage(participantId, content, type = "TEXT", imageIds = []) {
  const body = {
    participantId,
    content,
    type,
  };
  if (imageIds && imageIds.length > 0) {
    body.imageIds = imageIds;
  }
  return requestJson("/api/messages", {
    method: "POST",
    auth: true,
    body,
  });
}

/**
 * 标记消息已读
 * @param {string|number} messageId - 消息ID
 * @returns {Promise<{data: Object}>}
 */
export async function markMessageAsRead(messageId) {
  return requestJson(`/api/messages/${messageId}/read`, {
    method: "PATCH",
    auth: true,
  });
}

/**
 * 标记会话全部已读
 * @param {string|number} conversationId - 会话ID
 * @returns {Promise<{data: Object}>}
 */
export async function markConversationAsRead(conversationId) {
  return requestJson(`/api/conversations/${conversationId}/read-all`, {
    method: "PATCH",
    auth: true,
  });
}

/**
 * 撤回消息（2分钟内）
 * @param {string|number} messageId - 消息ID
 * @returns {Promise<{data: Object}>}
 */
export async function recallMessage(messageId) {
  return requestJson(`/api/messages/${messageId}/recall`, {
    method: "PATCH",
    auth: true,
  });
}

/**
 * 删除消息（仅对自己隐藏）
 * @param {string|number} messageId - 消息ID
 * @returns {Promise<{data: Object}>}
 */
export async function deleteMessage(messageId) {
  return requestJson(`/api/messages/${messageId}`, {
    method: "DELETE",
    auth: true,
  });
}

/**
 * 获取未读消息总数
 * @returns {Promise<{data: {unreadCount: number}}>}
 */
export async function getUnreadMessageCount() {
  return requestJson("/api/messages/unread-count", {
    method: "GET",
    auth: true,
  });
}

// 默认导出所有函数作为对象
export default {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  getUnreadNotificationCount,
  getOrCreateConversation,
  getConversations,
  getConversationMessages,
  sendMessage,
  markMessageAsRead,
  markConversationAsRead,
  recallMessage,
  deleteMessage,
  getUnreadMessageCount,
};
