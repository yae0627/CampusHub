# CampusHub 评价 API 文档（后端实现规范）

> 基于 `frontend/src/services/reviewApi.js` 分析生成。
>
> **状态**: 后端尚未实现。本文档作为后端开发的接口规范，字段定义来源于前端现有调用代码与数据消费方式。

---

## 通用约定

### 统一响应体 `ApiResponse<T>`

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

所有接口均需携带 Bearer Token：

```
Authorization: Bearer <token>
```

---

## 接口列表

### 1. 提交评价

```
POST /api/reviews
```

**认证**: 需要

**请求体**:

```json
{
  "orderId": "Long (必填，订单 ID)",
  "score": "number (必填，评分 0.0 ~ 5.0，最多 1 位小数)",
  "content": "string (必填，评价内容)"
}
```

**业务规则**:
- 仅订单参与方（发布方/接单方）可评价
- 订单状态必须为 `COMPLETED`（双方已完成确认）
- 同一用户对同一订单只能评价一次（`ORDER_ALREADY_EVALUATED`）
- 评价内容不能为空，长度建议限制在 500 字符以内
- 评分范围 0.0 ~ 5.0，保留 1 位小数
- 提交成功后刷新订单详情以获取最新状态

**响应体 `data`**: 返回创建的评价基本信息。

**建议响应**:

```json
{
  "code": 2000,
  "message": "评价提交成功",
  "data": {
    "reviewId": "Long",
    "orderId": "Long",
    "score": "number",
    "content": "string",
    "createdDate": "string (ISO 8601)"
  }
}
```

**前端使用位置**: `useOrderOperations.submitReview()` → `OrderDetailView.handleSubmitReview()`

---

### 2. 获取订单评价列表

```
GET /api/orders/{orderId}/reviews
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `orderId` | `Long` | 订单 ID |

**权限控制**:
- 仅订单参与方（发布方/接单方）可查看
- **评价互见规则**: 只有当双方都完成评价后，才能查看对方的评价内容和评分；在此之前，只能看到自己的评价。若双方未全部评价，返回的评价列表中对他人的评价数据做掩码处理（返回空内容或标记为不可见）

**前端消费的字段**（从评价列表项读取）:

| 字段 | 类型 | 说明 | 前端使用方式 |
|------|------|------|-------------|
| `reviewId` | `Long` | 评价 ID | 列表 `v-for` key |
| `fromUserId` | `string` | 评价者用户 ID | 判断发布方/接单方头像样式 |
| `fromUserName` | `string` | 评价者昵称 | 显示用户名和头像首字母 |
| `score` | `number` | 评分 0.0~5.0 | 五星评分渲染 `((score / 5) * 100)%` 宽度 |
| `content` | `string` | 评价内容文本 | 显示评价正文 |
| `createdDate` | `string` | 评价时间 | 显示为本地日期格式 |

**建议响应 `data`**:

```json
[
  {
    "reviewId": "Long",
    "orderId": "Long",
    "fromUserId": "string",
    "fromUserName": "string",
    "score": "number (0.0 ~ 5.0)",
    "content": "string",
    "createdDate": "string (ISO 8601)"
  }
]
```

> **注意**: 前端期望 `data` 是**数组**而非分页对象。`useOrderOperations` 中 `orderReviews.value = revResponse.data || []` 确认了这一点。

**前端使用位置**: `useOrderOperations.fetchOrderDetail()` → `OrderDetailView` 评价展示区

---

### 3. 修改评价

```
PUT /api/reviews/{reviewId}
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `reviewId` | `Long` | 评价 ID |

**请求体**:

```json
{
  "score": "number (可选，评分 0.0 ~ 5.0)",
  "content": "string (可选，评价内容)"
}
```

**业务规则**:
- 仅评价作者可修改自己的评价
- 可能需要限制修改次数或时间窗口（参考 ErrorCode `REVIEW_CANNOT_UPDATE`）
- 对方已查看评价后可能禁止修改（防止恶意篡改）

**响应体 `data`**: `null` 或返回修改后的评价信息。

**前端使用位置**: 已定义暂未使用

---

### 4. 删除评价

```
DELETE /api/reviews/{reviewId}
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `reviewId` | `Long` | 评价 ID |

**业务规则**:
- 仅评价作者或管理员可删除
- 可能限制删除条件（参考 ErrorCode `REVIEW_CANNOT_DELETE`，如对方已查看后不可删除）
- 删除后信用分可能需要回滚（如果评价影响信用分）

**响应体 `data`**: `null`

**前端使用位置**: 已定义暂未使用

---

## 业务规则详解

### 评价互见机制

这是评价系统的核心业务规则。`OrderDetailView` 中有一段隐私提示：

> "评价互见功能已开启：只有双方都完成评价后，才能查看对方的具体内容。目前您只能看到自己的评价。"

**实现建议**:
- 后端查询评价列表时，判断订单双方是否都已完成评价（`COUNT(review) = 2`）
- 若不足 2 条，对非本人的评价做掩码处理（`content` 返回空字符串或 `"[对方尚未完成评价，暂不可见]"`，`score` 返回 `null` 或 `0`）
- 若已有 2 条，正常返回所有评价的完整数据
- 前端通过 `v-if="status === '待评价'"` 判断显示隐私提示，这里的 `status` 是订单状态。因此订单从 `COMPLETED` 到双方评价完毕之间，状态可能保持为 `COMPLETED` 或新增中间状态

### 与订单状态的联动

```
进行中 → 双方确认完成 → 待评价(COMPLETED) → 双方评价完毕 → 已完成(终态)
```

- 订单双方确认完成（`completeFlag = 3`）后，订单状态变为 `COMPLETED`
- 此时双方可以提交评价
- 双方都提交评价后，订单状态可推进到最终完成状态（或保持 `COMPLETED`）

### 与信用分的联动（可选）

评价提交后可能影响被评价方的信用分：
- 高分评价（如 ≥4.0）可为对方增加信用分
- 低分评价（如 ≤2.0）可为对方减少信用分
- 建议通过 `CreditRecord` 记录每次评价导致的信用变动

---

## 前端调用关系总览

| 前端函数 | HTTP 方法 | API 路径 | 调用位置 |
|----------|-----------|----------|----------|
| `createReview()` | `POST` | `/api/reviews` | `useOrderOperations.submitReview()` |
| `getOrderReviews()` | `GET` | `/api/orders/{orderId}/reviews` | `useOrderOperations.fetchOrderDetail()` |
| `updateReview()` | `PUT` | `/api/reviews/{reviewId}` | 已定义暂未使用 |
| `deleteReview()` | `DELETE` | `/api/reviews/{reviewId}` | 已定义暂未使用 |

---

## 建议领域模型

### Review 实体属性

| 属性 | 类型 | 说明 |
|------|------|------|
| `reviewId` | `Long` | 评价唯一标识 |
| `orderId` | `Long` | 关联订单 ID（外键） |
| `reviewerId` | `Long` | 评价者用户 ID |
| `targetUserId` | `Long` | 被评价者用户 ID |
| `score` | `BigDecimal` | 评分（0.0 ~ 5.0，精度 1 位小数） |
| `content` | `String` | 评价内容 |
| `status` | `ReviewStatus` | 评价状态（ACTIVE / DELETED） |
| `createdDate` | `LocalDateTime` | 创建时间 |
| `updatedDate` | `LocalDateTime` | 最后更新时间 |

### 约束

- `orderId` + `reviewerId` 唯一约束（同一用户对同一订单只能评价一次）
- `reviewerId` 必须等于订单的 `clientId` 或 `providerId`
- `targetUserId` 为订单的另一方（若 reviewer 是 client，target 就是 provider；反之亦然）
- `score` 范围 [0.0, 5.0]

### ReviewStatus 枚举

| 值 | 说明 |
|------|------|
| `ACTIVE` | 正常 |
| `DELETED` | 已删除 |

### 已有错误码（供参考）

后端 `ErrorCode` 中已预定义了以下评价相关错误码：

| 错误码 | code | message |
|--------|------|---------|
| `REVIEW_NOT_FOUND` | 40400 | 评价不存在 |
| `REVIEW_ACCESS_DENIED` | 40401 | 无权进行该操作 |
| `REVIEW_DELETED` | 40402 | 评价已被删除 |
| `ORDER_NOT_COMPLETED` | 40450 | 订单未完成，无法评价 |
| `ORDER_ALREADY_EVALUATED` | 40451 | 订单已评价，无法重复评价 |
| `REVIEW_CONTENT_BLANK` | 40452 | 评价内容不能为空 |
| `REVIEW_CONTENT_TOO_LONG` | 40453 | 评价内容长度不能超过 500 字符 |
| `REVIEW_RATING_OUT_OF_RANGE` | 40454 | 评分必须在 1 到 5 之间 |
| `REVIEW_CANNOT_UPDATE` | 40455 | 评价无法修改 |
| `REVIEW_CANNOT_DELETE` | 40456 | 评价无法删除 |
