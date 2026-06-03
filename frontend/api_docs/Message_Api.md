# CampusHub 消息与通知 API 文档（后端实现规范）

> 基于 `frontend/src/services/messageApi.js` 分析生成。
>
> **状态**: 后端尚未实现。本文档作为后端开发的接口规范，字段定义来源于前端现有调用代码与数据消费方式。

---

## 通用约定

### 统一响应体 `ApiResponse<T>`

所有接口需返回以下 JSON 结构（与现有 `ApiResponse` 一致）：

```json
{
  "code": 2000,
  "message": "操作成功",
  "data": { ... }
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `code` | `int` | 状态码，`2000` 表示成功 |
| `message` | `string` | 提示消息 |
| `data` | `T` / `null` | 响应数据，失败时为 `null` |

### 认证方式

所有接口均需携带 Bearer Token（`auth: true`）：

```
Authorization: Bearer <token>
```

### 消息类型枚举

| 类型值 | 说明 |
|--------|------|
| `TEXT` | 文本消息（用户聊天） |
| `ORDER_NOTIFICATION` | 订单相关通知（订单申请、订单状态流转、订单评价） |
| `CREDIT_NOTIFICATION` | 信用分变动通知 |
| `SYSTEM_NOTIFICATION` | 系统通知（预留） |
| `CONFLICT_NOTIFICATION` | 冲突通知（纠纷和举报相关） |

---

## 一、通知接口（NotificationController）

**基础路径**: `/api/notifications`

### 1. 获取系统通知列表

```
GET /api/notifications
```

**认证**: 需要

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `type` | `string` | 否 | 通知类型筛选，见消息类型枚举 |
| `isRead` | `boolean` | 否 | 已读状态筛选（`true`/`false`） |

**前端使用位置**: 系统通知列表页面

**前端消费的字段**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `notificationId` | `Long` | 通知 ID |
| `type` | `string` | 通知类型 |
| `title` | `string` | 通知标题 |
| `content` | `string` | 通知内容 |
| `isRead` | `boolean` | 是否已读 |
| `relatedId` | `Long` | 关联对象 ID（如订单 ID、评价 ID 等） |
| `createdDate` | `string` | 创建时间（ISO 8601） |

**建议响应 `data` 结构**:

```json
[
  {
    "notificationId": "Long",
    "type": "string",
    "title": "string",
    "content": "string",
    "isRead": "boolean",
    "relatedId": "Long",
    "createdDate": "string (ISO 8601)"
  }
]
```

---

### 2. 标记单个通知已读

```
PATCH /api/notifications/{notificationId}/read
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `notificationId` | `Long` | 通知 ID |

**请求体**: 无

**响应体 `data`**: 返回更新后的通知对象或 `null`

**前端使用位置**: 点击通知列表项时标记已读

**建议响应**:

```json
{
  "code": 2000,
  "message": "标记已读成功",
  "data": {
    "notificationId": "Long",
    "isRead": true
  }
}
```

---

### 3. 标记全部通知已读

```
PATCH /api/notifications/read-all
```

**认证**: 需要

**请求体**: 无

**响应体 `data`**: `null` 或统计信息

**前端使用位置**: 通知列表的"全部已读"按钮

**建议响应**:

```json
{
  "code": 2000,
  "message": "全部标记已读",
  "data": null
}
```

---

### 4. 获取未读通知数量

```
GET /api/notifications/unread-count
```

**认证**: 需要

**响应体 `data`**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `unreadCount` | `int` | 未读通知数量 |

**前端使用位置**: 顶部导航栏通知图标的红点数字

**建议响应**:

```json
{
  "code": 2000,
  "message": "成功",
  "data": {
    "unreadCount": 5
  }
}
```

---

## 二、会话接口（ConversationController）

**基础路径**: `/api/conversations`

### 5. 获取会话列表（私聊列表）

```
GET /api/conversations
```

**认证**: 需要

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `keyword` | `string` | 否 | 按用户昵称搜索 |

**前端使用位置**: 消息列表页面，展示所有私聊会话

**前端消费的字段**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `conversationId` | `Long` | 会话 ID |
| `participantId` | `Long` | 对方用户 ID |
| `participantName` | `string` | 对方昵称 |
| `participantAvatar` | `string` | 对方头像 URL |
| `lastMessage` | `string` | 最后一条消息内容（预览） |
| `lastMessageTime` | `string` | 最后一条消息时间（ISO 8601） |
| `unreadCount` | `int` | 未读消息数 |

**建议响应 `data` 结构**:

```json
[
  {
    "conversationId": "Long",
    "participantId": "Long",
    "participantName": "string",
    "participantAvatar": "string (URL)",
    "lastMessage": "string",
    "lastMessageTime": "string (ISO 8601)",
    "unreadCount": "int"
  }
]
```

---

### 6. 获取特定会话的消息列表

```
GET /api/conversations/{conversationId}/messages
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `conversationId` | `Long` | 会话 ID |

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `pageNum` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 20 |

**前端使用位置**: 会话详情页面，展示消息列表

**前端消费的字段**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `messageId` | `Long` | 消息 ID |
| `senderId` | `Long` | 发送者用户 ID |
| `senderName` | `string` | 发送者昵称 |
| `senderAvatar` | `string` | 发送者头像 URL |
| `content` | `string` | 消息内容 |
| `type` | `string` | 消息类型 |
| `isRead` | `boolean` | 当前用户是否已读 |
| `sendTime` | `string` | 发送时间（ISO 8601） |
| `isRecalled` | `boolean` | 是否已撤回 |

**建议响应 `data` 结构**:

```json
{
  "items": [
    {
      "messageId": "Long",
      "senderId": "Long",
      "senderName": "string",
      "senderAvatar": "string (URL)",
      "content": "string",
      "type": "string",
      "isRead": "boolean",
      "sendTime": "string (ISO 8601)",
      "isRecalled": "boolean"
    }
  ],
  "total": 100,
  "pageNum": 1,
  "pageSize": 20
}
```

---

### 7. 标记会话全部已读

```
PATCH /api/conversations/{conversationId}/read-all
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `conversationId` | `Long` | 会话 ID |

**请求体**: 无

**响应体 `data`**: `null`

**业务逻辑**:
- 将该会话中的所有消息标记为当前用户已读
- 更新会话的 `unreadCount` 为 0

**前端使用位置**: 打开会话详情时自动调用

**建议响应**:

```json
{
  "code": 2000,
  "message": "标记已读成功",
  "data": null
}
```

---

## 三、消息接口（MessageController）

**基础路径**: `/api/messages`

### 8. 发送消息

```
POST /api/messages
```

**认证**: 需要

**请求体**:

```json
{
  "participantId": "Long (必填，接收方用户 ID)",
  "content": "string (必填，消息内容)",
  "type": "string (可选，消息类型，默认 TEXT)"
}
```

**业务逻辑**:
- 创建新消息或会话
- 如果与该用户不存在会话，自动创建会话
- 消息类型默认为 `TEXT`
- 不能给自己发送消息

**前端消费**:
- `content` 来自用户输入的文本框
- `type` 固定为 `TEXT`（除非系统主动发送其他类型消息）

**前端使用位置**: 会话详情页面的消息输入框提交

**建议响应 `data` 结构**:

```json
{
  "messageId": "Long",
  "senderId": "Long",
  "senderName": "string",
  "content": "string",
  "type": "string",
  "isRead": false,
  "sendTime": "string (ISO 8601)",
  "conversationId": "Long"
}
```

---

### 9. 标记单个消息已读

```
PATCH /api/messages/{messageId}/read
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `messageId` | `Long` | 消息 ID |

**请求体**: 无

**响应体 `data`**: `null` 或更新后的消息对象

**业务逻辑**:
- 标记消息为当前用户已读
- 仅当前消息的接收方可操作

**前端使用位置**: 加载消息列表后逐条标记已读

**建议响应**:

```json
{
  "code": 2000,
  "message": "标记已读成功",
  "data": null
}
```

---

### 10. 撤回消息（2分钟内）

```
PATCH /api/messages/{messageId}/recall
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `messageId` | `Long` | 消息 ID |

**请求体**: 无

**业务逻辑**:
- 仅发送者可撤回消息
- 仅发送后 2 分钟内可撤回
- 撤回后消息内容应显示为"该消息已撤回"
- 更新消息的 `isRecalled` 标记为 `true`

**权限控制**:
- 当前用户必须是消息的发送者
- 消息发送时间在 2 分钟内

**响应体 `data`**: `null`

**前端使用位置**: 消息长按菜单的"撤回"选项

**建议响应**:

```json
{
  "code": 2000,
  "message": "消息撤回成功",
  "data": null
}
```

**错误响应示例**:

```json
{
  "code": 4001,
  "message": "超过撤回时限（2分钟）",
  "data": null
}
```

---

### 11. 删除消息（仅对自己隐藏）

```
DELETE /api/messages/{messageId}
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `messageId` | `Long` | 消息 ID |

**请求体**: 无

**业务逻辑**:
- 删除消息对当前用户的可见性（软删除）
- 消息在数据库中保留，但该用户无法看到
- 对方仍可看到该消息（除非对方也删除）
- 与撤回不同：删除无时间限制，撤回会通知对方

**响应体 `data`**: `null`

**前端使用位置**: 消息长按菜单的"删除"选项

**建议响应**:

```json
{
  "code": 2000,
  "message": "消息已删除",
  "data": null
}
```

---

### 12. 获取未读消息总数

```
GET /api/messages/unread-count
```

**认证**: 需要

**响应体 `data`**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `unreadCount` | `int` | 所有会话中的未读消息总数 |

**前端使用位置**: 顶部导航栏消息图标的红点数字

**业务逻辑**:
- 统计当前用户在所有会话中的未读消息数量
- 不包括已删除的消息

**建议响应**:

```json
{
  "code": 2000,
  "message": "成功",
  "data": {
    "unreadCount": 12
  }
}
```

---

## 数据库设计建议

### Notification（通知表）

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| `notification_id` | BIGINT PK | Y | 自增主键 |
| `recipient_id` | BIGINT | Y | 接收者 ID |
| `type` | VARCHAR(50) | Y | 通知类型 |
| `title` | VARCHAR(255) | | 标题 |
| `content` | TEXT | | 内容 |
| `is_read` | BOOLEAN | Y | 是否已读 |
| `related_id` | BIGINT | Y | 关联对象 ID |
| `created_date` | DATETIME | Y | 创建时间 |

### Conversation（会话表）

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| `conversation_id` | BIGINT PK | Y | 自增主键 |
| `user_id_1` | BIGINT | Y | 参与者 1 |
| `user_id_2` | BIGINT | Y | 参与者 2 |
| `last_message_id` | BIGINT | | 最后消息 ID |
| `last_message_time` | DATETIME | Y | 最后消息时间 |
| `created_date` | DATETIME | | 创建时间 |
| `updated_date` | DATETIME | | 更新时间 |

> **唯一索引**: (`user_id_1`, `user_id_2`) 确保两个用户间只有一个会话

### Message（消息表）

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| `message_id` | BIGINT PK | Y | 自增主键 |
| `conversation_id` | BIGINT | Y | 会话 ID |
| `sender_id` | BIGINT | Y | 发送者 ID |
| `receiver_id` | BIGINT | | 接收者 ID |
| `content` | TEXT | | 内容 |
| `type` | VARCHAR(50) | Y | 消息类型 |
| `is_read` | BOOLEAN | Y | 接收者是否已读 |
| `is_recalled` | BOOLEAN | Y | 是否已撤回 |
| `is_deleted_by_sender` | BOOLEAN | | 发送者是否删除 |
| `is_deleted_by_receiver` | BOOLEAN | | 接收者是否删除 |
| `send_time` | DATETIME | Y | 发送时间 |
| `created_date` | DATETIME | | 创建时间 |

---

## 前端调用流程图

```
消息模块初始化
    ↓
[顶部导航] 加载 unreadCount（通知 + 消息）
    ↓
[消息列表] getConversations → 显示会话列表
    ↓
[用户点击会话]
    ├─ getConversationMessages → 加载消息列表
    ├─ markConversationAsRead-all → 标记已读
    └─ 监听新消息（WebSocket 或轮询）
    ↓
[用户发送消息]
    └─ sendMessage → 创建消息，更新 UI

[用户操作消息]
    ├─ markMessageAsRead → 标记单条消息已读
    ├─ recallMessage → 撤回消息（2分钟内）
    └─ deleteMessage → 删除消息（对自己隐藏）

[系统通知]
    ├─ getNotifications → 加载通知列表
    ├─ markNotificationAsRead → 标记单条已读
    └─ markAllNotificationsAsRead → 全部已读
```

---

## 常见错误响应

| 错误场景 | 建议 HTTP Code | 建议 Message |
|--------|------------|----------|
| 用户认证失败 | 401 | `用户未登录或 Token 过期` |
| 权限不足 | 403 | `无权限访问该资源` |
| 资源不存在 | 404 | `通知/消息/会话不存在` |
| 撤回超时（>2分钟） | 400 | `超过撤回时限（2分钟）` |
| 给自己发消息 | 400 | `不能给自己发送消息` |
| 会话不存在 | 404 | `会话不存在` |

---

## 实现优先级

1. **高优先级**（核心功能）:
   - 发送消息 / 获取消息列表
   - 标记消息已读
   - 获取会话列表

2. **中优先级**（交互功能）:
   - 撤回消息
   - 删除消息
   - 获取未读计数

3. **低优先级**（增强体验）:
   - 通知系统
   - 会话搜索
   - 消息类型细分
