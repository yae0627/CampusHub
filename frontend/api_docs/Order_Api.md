# CampusHub 订单与接单请求 API 文档（后端实现规范）

> 基于 `frontend/src/services/orderApi.js` 和 `frontend/src/services/orderRequestApi.js` 分析生成。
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

### 分页响应结构

```json
{
  "items": [ ... ],
  "total": 100,
  "page": 1,
  "pageSize": 10
}
```

### 认证方式

所有接口均需携带 Bearer Token（`auth: true`）：

```
Authorization: Bearer <token>
```

---

## 一、订单接口（OrderController）

**基础路径**: `/api/orders`

### 1. 获取当前用户的订单列表

```
GET /api/orders/me
```

**认证**: 需要

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `role` | `string` | 否 | 角色筛选：`publisher`（我发布的）/ `taker`（我接单的）。不传则返回全部 |
| `status` | `string` | 否 | 状态筛选（见下方状态枚举） |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10 |

**前端使用位置**: `useDirectory.fetchDirectoryData()` → 在"我的订单"Tab 中展示

**前端消费的卡片字段**（`useContentMapper.mapOrderToCard()` 从列表项中读取）:

| 字段 | 类型 | 说明 |
|------|------|------|
| `orderId` | `Long` | 订单 ID |
| `demandTitle` | `string` | 关联需求标题 |
| `status` | `string` | 订单状态 |
| `reward` | `number` | 报酬金额（优先使用） |
| `amount` | `number` | 金额（`reward` 不存在时的备选） |
| `location` | `string` | 地点（优先使用） |
| `campus` | `string` | 校区（`location` 不存在时的备选） |
| `publisherId` | `string` | 发布方用户 ID |
| `publisherName` | `string` | 发布方昵称 |
| `takerId` | `string` | 接单方用户 ID |
| `takerName` | `string` | 接单方昵称 |

**建议响应 `data` 结构**:

```json
{
  "items": [
    {
      "orderId": "Long",
      "demandId": "Long",
      "demandTitle": "string",
      "status": "string",
      "reward": "number",
      "amount": "number",
      "location": "string",
      "campus": "string",
      "publisherId": "string",
      "publisherName": "string",
      "takerId": "string",
      "takerName": "string",
      "createdDate": "string (ISO 8601)",
      "deadline": "string (ISO 8601)"
    }
  ],
  "total": 20,
  "page": 1,
  "pageSize": 10
}
```

---

### 2. 获取订单详情

```
GET /api/orders/{orderId}
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `orderId` | `Long` | 订单 ID |

**权限控制**: 仅订单双方（发布方/接单方）可查看详情。纠纷状态下可放宽为公开访问（用于仲裁）。

**前端使用位置**: `useOrderOperations.fetchOrderDetail()` → `OrderDetailView`

**前端消费的全部字段**（从 `orderDetail.value` 读取）:

| 字段 | 类型 | 说明 | 前端使用方式 |
|------|------|------|-------------|
| `orderId` | `Long` | 订单 ID | 显示订单编号 `#{{ orderId }}`、取消/完成操作参数 |
| `demandId` | `Long` | 关联需求 ID | 点击跳转 `/demand/{{ demandId }}` |
| `demandTitle` | `string` | 关联需求标题 | 显示"关联需求" |
| `reward` | `number` | 报酬金额 | 显示 `￥{{ reward }}` |
| `status` | `string` | 订单状态 | 驱动状态横幅与操作按钮展示，见下方状态枚举 |
| `createdDate` | `string` | 创建时间 | 显示 |
| `deadline` | `string` | 任务截止时间 | 显示 |
| `completedDate` | `string` | 完成时间 | 条件显示（仅已完成时有值） |
| `publisherId` | `string` | 发布方用户 ID | 权限判断 `isOrderParty` |
| `publisherName` | `string` | 发布方昵称 | 显示"项目成员" |
| `takerId` | `string` | 接单方用户 ID | 权限判断 `isOrderParty` |
| `takerName` | `string` | 接单方昵称 | 显示"项目成员" |
| `myCancel` | `boolean` | 当前用户是否已申请取消 | 双方取消确认逻辑 |
| `peerCancel` | `boolean` | 对方是否已申请取消 | 双方取消 → status 变为"已取消" |
| `myComplete` | `boolean` | 当前用户是否已确认完成 | 双方完成确认逻辑 |
| `peerComplete` | `boolean` | 对方是否已确认完成 | 双方完成 → status 变为"待评价" |

**建议响应 `data` 结构**:

```json
{
  "orderId": "Long",
  "demandId": "Long",
  "demandTitle": "string",
  "reward": "number",
  "amount": "number",
  "status": "string",
  "createdDate": "string (ISO 8601)",
  "deadline": "string (ISO 8601)",
  "completedDate": "string (ISO 8601，可为 null)",
  "publisherId": "string",
  "publisherName": "string",
  "takerId": "string",
  "takerName": "string",
  "myCancel": "boolean",
  "peerCancel": "boolean",
  "myComplete": "boolean",
  "peerComplete": "boolean"
}
```

---

### 3. 创建订单（直接接单）

```
POST /api/orders
```

**认证**: 需要

**请求体**:

```json
{
  "demandId": "Long (必填，需求 ID)"
}
```

**业务逻辑**:
- 当需求 `needApproval` 为 `false` 时，接单方直接创建订单，无需发布方审批
- 创建成功后，需求的 `demandStatus` 应更新为 `IN_PROGRESS` 等对应状态
- 接单方不能接自己发布的需求

**响应体 `data`**: 返回创建成功的订单基本信息即可，前端主要读取 `message` 进行 toast 提示。

**建议响应**:

```json
{
  "code": 2000,
  "message": "接单成功，已生成订单",
  "data": {
    "orderId": "Long",
    "demandId": "Long",
    "status": "string"
  }
}
```

**前端使用位置**: `DemandDetailView.handleTakeOrderConfirm()`（无审批流程时）

---

### 4. 确认完成订单

```
PUT /api/orders/{orderId}/complete
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `orderId` | `Long` | 订单 ID |

**业务逻辑**:
- 订单双方均可调用，标记"己方已完成"
- 当双方都确认完成后，订单状态自动变为"待评价"
- 仅"进行中"状态可执行此操作

**请求体**: 无

**响应体 `data`**: `null`（前端调用后自行设置 `myComplete = true` 并检查 `peerComplete` 来更新状态）

**前端使用位置**: `useOrderOperations.completeOrderAction()` → `OrderDetailView`

---

### 5. 申请取消订单

```
PUT /api/orders/{orderId}/cancel
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `orderId` | `Long` | 订单 ID |

**业务逻辑**:
- 订单双方均可调用，标记"己方申请取消"
- 当双方都申请取消时，订单状态变为"已取消"
- 仅"进行中"状态可执行此操作

**请求体**: 无

**响应体 `data`**: `null`（前端调用后自行设置 `myCancel = true` 并检查 `peerCancel` 来更新状态）

**前端使用位置**: `useOrderOperations.applyCancel()` → `OrderDetailView`

---

### 订单状态枚举

前端 `OrderDetailView` 识别的状态值与对应的 UI 表现：

| 状态值 | 中文 | 图标 | 说明 |
|--------|------|------|------|
| `进行中` | 进行中 | ⚡ | 订单活跃，可操作完成/取消 |
| `待评价` | 待评价 | ⏳ | 双方确认完成，等待互相评价 |
| `已完成` | 已完成 | ✅ | 评价完毕，订单归档 |
| `已取消` | 已取消 | ❌ | 双方取消确认或单方取消 |
| `发起纠纷` | 发起纠纷 | ⚖️ | 进入纠纷流程 |

> **建议**: 后端可使用英文枚举值（如 `IN_PROGRESS`、`PENDING_REVIEW`、`COMPLETED`、`CANCELLED`、`DISPUTED`），然后在 `ApiResponse` 中转换为中文，或由前端做枚举映射。

---

## 二、接单请求接口（OrderRequestController）

**基础路径**: `/api/order-requests` 与 `/api/demands/{demandId}/order-requests`

### 6. 创建接单请求

```
POST /api/order-requests
```

**认证**: 需要

**请求体**:

```json
{
  "demandId": "Long (必填，需求 ID)"
}
```

**业务逻辑**:
- 当需求 `needApproval` / `isNeedAgree` 为 `true` 时，接单方需要先发送请求，等待发布方审批
- 同一用户对同一需求不应重复发送请求
- 不能对自己发布的需求发送请求

**响应体 `data`**: 返回请求基本信息。

**建议响应**:

```json
{
  "code": 2000,
  "message": "已发送接单请求，请等待发布方确认",
  "data": {
    "requestId": "Long",
    "demandId": "Long",
    "takerId": "string",
    "status": "string (如 PENDING)",
    "createdDate": "string (ISO 8601)"
  }
}
```

**前端使用位置**: `DemandDetailView.handleTakeOrderConfirm()`（有审批流程时）

---

### 7. 获取需求下的接单请求列表

```
GET /api/demands/{demandId}/order-requests
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `demandId` | `Long` | 需求 ID |

**权限控制**: 仅需求发布方可查看完整的请求列表。接单方调用时仅返回自己的请求（用于判断是否已发送过请求）。

**前端消费的字段**（从请求列表项读取）:

| 字段 | 类型 | 说明 | 前端使用方式 |
|------|------|------|-------------|
| `requestId` | `Long` | 请求 ID | 审批/拒绝/取消操作的参数 |
| `takerId` | `string` | 接单方用户 ID | 判断"我是否发过请求"（`r.takerId === user.userId`） |
| `takerName` | `string` | 接单方昵称 | 显示 |
| `status` | `string` | 请求状态 | 过滤与显示 |
| `createdDate` | `string` | 请求时间 | 显示 |

**建议响应 `data`**:

```json
[
  {
    "requestId": "Long",
    "demandId": "Long",
    "takerId": "string",
    "takerName": "string",
    "status": "string (如 PENDING / APPROVED / REJECTED / CANCELLED)",
    "message": "string (可选，接单备注)",
    "createdDate": "string (ISO 8601)"
  }
]
```

> 注意：前端期望返回 **数组**，而非分页对象。`DemandDetailView` 中 `const requests = reqRes?.data \|\| reqRes \|\| []` 说明 `data` 可直接是数组。

**前端使用位置**: `DemandDetailView.fetchDetail()`（检查已发送请求）、`DemandDetailView.openOrderRequests()`（弹窗展示请求列表）

---

### 8. 同意接单请求

```
POST /api/order-requests/{requestId}/approve
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `requestId` | `Long` | 请求 ID |

**业务逻辑**:
- 仅需求发布方可操作
- 审批通过后自动创建订单
- 该需求的其他待审批请求应自动拒绝（或标记为过期）
- 需求状态更新为进行中

**请求体**: 无

**响应体 `data`**: `null` 或返回创建的订单基本信息。

**前端使用位置**: `DemandDetailView.handleApprove()`

---

### 9. 拒绝接单请求

```
POST /api/order-requests/{requestId}/reject
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `requestId` | `Long` | 请求 ID |

**业务逻辑**:
- 仅需求发布方可操作
- 请求状态变为 `REJECTED`

**请求体**: 无

**响应体 `data`**: `null`

**前端使用位置**: `DemandDetailView.handleReject()`

---

### 10. 取消接单请求

```
POST /api/order-requests/{requestId}/cancel
```

**认证**: 需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `requestId` | `Long` | 请求 ID |

**业务逻辑**:
- 仅请求发起方（接单方）可取消自己的请求
- 请求状态变为 `CANCELLED`

**请求体**: 无

**响应体 `data`**: `null`

**前端使用位置**: `DemandDetailView.handleCancelConfirm()`

---

## 三、前端调用关系总览

| 前端函数 | HTTP 方法 | API 路径 | 调用位置 |
|----------|-----------|----------|----------|
| `getMyOrders()` | `GET` | `/api/orders/me` | `useDirectory.fetchDirectoryData()` |
| `getOrderDetail()` | `GET` | `/api/orders/{orderId}` | `useOrderOperations.fetchOrderDetail()` |
| `createOrder()` | `POST` | `/api/orders` | `DemandDetailView.handleTakeOrderConfirm()` |
| `completeOrder()` | `PUT` | `/api/orders/{orderId}/complete` | `useOrderOperations.completeOrderAction()` |
| `cancelOrder()` | `PUT` | `/api/orders/{orderId}/cancel` | `useOrderOperations.applyCancel()` |
| `createOrderRequest()` | `POST` | `/api/order-requests` | `DemandDetailView.handleTakeOrderConfirm()` |
| `getOrderRequestsByDemand()` | `GET` | `/api/demands/{demandId}/order-requests` | `DemandDetailView.fetchDetail()` / `openOrderRequests()` |
| `approveOrderRequest()` | `POST` | `/api/order-requests/{requestId}/approve` | `DemandDetailView.handleApprove()` |
| `rejectOrderRequest()` | `POST` | `/api/order-requests/{requestId}/reject` | `DemandDetailView.handleReject()` |
| `cancelOrderRequest()` | `POST` | `/api/order-requests/{requestId}/cancel` | `DemandDetailView.handleCancelConfirm()` |

---

## 四、业务规则建议

### 订单生命周期

```
                  ┌─ 双方取消 ──→ 已取消
                  │
发布需求 → 接单 → 进行中 ── 双方完成 ──→ 待评价 ── 双方评价 ──→ 已完成
                  │                        │
                  └─ 纠纷                   └─ 发起纠纷 ──→ ...
```

**审批流程分支**:
- `needApproval = false`: 接单方调用 `POST /api/orders` 直接创建订单
- `needApproval = true`: 接单方调用 `POST /api/order-requests` 创建请求 → 发布方调用 `approve`/`reject` 处理

### 权限矩阵

| 操作 | 发布方 | 接单方 | 其他用户 |
|------|--------|--------|----------|
| 查看订单详情 | ✅ | ✅ | 仅纠纷状态 |
| 确认完成 | ✅ | ✅ | ❌ |
| 申请取消 | ✅ | ✅ | ❌ |
| 查看接单请求列表 | ✅ | 仅自己的 | ❌ |
| 同意/拒绝请求 | ✅ | ❌ | ❌ |
| 取消请求 | ❌ | ✅（仅自己的） | ❌ |

### 双方确认机制

- **完成确认**: 采用双方独立确认模式，任一方调用 `complete` 标记己方完成（`myComplete`），双方都确认后状态切换为"待评价"
- **取消确认**: 同理，任一方调用 `cancel` 标记己方申请取消（`myCancel`），双方都申请后状态切换为"已取消"
- 建议将来支持单方超时自动取消 / 自动完成

### 与需求的关联

- 订单创建后，需求的 `demandStatus` 应更新为 `IN_PROGRESS`
- 订单完成后，需求状态更新为 `COMPLETED`
- 订单取消后，需求状态恢复为 `OPEN`
- `DemandDetailResponse` 中建议包含 `orderId` 字段，便于前端从需求详情直接跳转订单

---

## 五、与其他模块的关联

### reviewApi（评价接口）

`useOrderOperations` 中引用了 `reviewApi`:
- `createReview({ orderId, score, content })` — 提交评价，`score` 范围 0~5，保留 1 位小数
- `getOrderReviews(orderId)` — 获取订单评价列表，返回 `{ reviewId, fromUserId, fromUserName, score, content, createdDate }`

评价模块也需要后端实现，建议作为订单模块的子资源（`/api/orders/{orderId}/reviews`）。

### creditApi（信用接口）

`DemandDetailView` 中获取作者信用分：
- `getUserCredit(authorId)` — 获取用户信用分，用于在需求详情页展示作者的信用评级

信用模块应已部分实现（后端 `CreditRecord` 领域对象已存在）。
