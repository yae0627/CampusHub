# 纠纷模块 API 文档

> 本文档根据前端 `disputeApi.js` 分析生成，用于指导后端 Controller、ApplicationService、Domain 层开发。

## 基础信息

- **Base URL**: `/api`
- **认证方式**: Bearer Token，通过 `Authorization` 请求头传递
- **请求格式**: `Content-Type: application/json`
- **响应格式**: 统一使用 `ApiResponse<T>` 包裹

```json
{
  "code": 2000,
  "message": "操作成功",
  "data": { }
}
```

- 成功码：`2000`
- 错误码：参见 `ErrorCode` 枚举

---

## 1. 发起纠纷投诉

创建一条针对订单的纠纷/争议。

- **URL**: `POST /api/disputes`
- **认证**: 是

### 请求体

```json
{
  "orderId": 10001,
  "reason": "接单方未按时完成需求内容",
  "images": [10, 11, 12]
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| orderId | Long | 是 | 关联的订单ID |
| reason | String | 是 | 投诉原因，建议限制 500 字符 |
| images | List\<Long\> | 否 | 举证图片ID列表，来自图片上传接口 |

### 响应

```json
{
  "code": 2000,
  "message": "纠纷提交成功",
  "data": {
    "disputeId": 5001,
    "orderId": 10001,
    "status": "OPEN",
    "createdDate": "2026-05-26T10:30:00"
  }
}
```

### 业务规则

- 只有订单参与方（发布方/接单方）可以发起纠纷
- 同一订单同时只能有一个进行中的纠纷
- 订单必须处于非初始状态（如已接单、进行中等）

### 建议后端 DTO

- 请求：`CreateDisputeRequest`
- 响应：`CreateDisputeResponse`

---

## 2. 查看纠纷详情

查看某个纠纷的详细信息，包括投票情况。

- **URL**: `GET /api/disputes/{disputeId}`
- **认证**: 是

### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 纠纷ID |

### 响应

```json
{
  "code": 2000,
  "message": "获取纠纷详情成功",
  "data": {
    "disputeId": 5001,
    "orderId": 10001,
    "reason": "接单方未按时完成需求内容",
    "images": [10, 11, 12],
    "status": "VOTING",
    "supportCount": 15,
    "opposeCount": 3,
    "myVote": "SUPPORT",
    "complainantId": "1001",
    "complainantName": "张三",
    "respondentId": "1002",
    "respondentName": "李四",
    "createdDate": "2026-05-26T10:30:00",
    "resolvedDate": null
  }
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 纠纷ID |
| orderId | Long | 关联订单ID |
| reason | String | 投诉原因 |
| images | List\<Long\> | 举证图片ID列表 |
| status | String | 纠纷状态：`OPEN` / `VOTING` / `RESOLVED` / `CLOSED` |
| supportCount | int | 支持票数 |
| opposeCount | int | 反对票数 |
| myVote | String | 当前用户的投票（`SUPPORT` / `OPPOSE` / `null`） |
| complainantId | String | 投诉人ID |
| complainantName | String | 投诉人昵称 |
| respondentId | String | 被投诉人ID |
| respondentName | String | 被投诉人昵称 |
| createdDate | LocalDateTime | 创建时间 |
| resolvedDate | LocalDateTime | 解决时间 |

### 建议后端 DTO

- 响应：`DisputeDetailResponse`

---

## 3. 查看订单关联的纠纷

根据订单ID查询其关联的纠纷信息。

- **URL**: `GET /api/orders/{orderId}/dispute`
- **认证**: 是

### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| orderId | Long | 订单ID |

### 响应

返回结构与"纠纷详情"一致（同一 `DisputeDetailResponse`）。

### 业务规则

- 如果订单没有关联纠纷，返回 `null` 或抛出 `DISPUTE_NOT_FOUND`

### 建议后端 DTO

- 响应：`DisputeDetailResponse`（复用）

---

## 4. 获取纠纷列表

分页查询纠纷列表，支持按用户范围筛选。

- **URL**: `GET /api/disputes`
- **认证**: 是

### 查询参数

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| scope | String | 是 | `"my"` 仅查看与我相关的纠纷；`"all"` 查看全部（需要管理员权限） |
| page | int | 否 | 页码，默认 1 |
| pageSize | int | 否 | 每页条数，默认 10 |

### 响应

```json
{
  "code": 2000,
  "message": "获取纠纷列表成功",
  "data": {
    "items": [
      {
        "disputeId": 5001,
        "orderId": 10001,
        "reason": "接单方未按时完成需求内容",
        "status": "VOTING",
        "supportCount": 15,
        "opposeCount": 3,
        "complainantName": "张三",
        "respondentName": "李四",
        "createdDate": "2026-05-26T10:30:00"
      }
    ],
    "total": 25,
    "page": 1,
    "pageSize": 10
  }
}
```

### 建议后端 DTO

- 请求参数：直接使用 `@RequestParam`
- 响应列表项：`DisputeListItemResponse`
- 分页响应：`DisputePageResponse`

---

## 5. 公众投票

对纠纷进行投票（支持/反对）。

- **URL**: `POST /api/disputes/{disputeId}/votes`
- **认证**: 是

### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 纠纷ID |

### 请求体

```json
{
  "type": "SUPPORT"
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| type | String | 是 | 投票类型：`"SUPPORT"`（支持投诉方）或 `"OPPOSE"`（反对投诉方） |

### 响应

```json
{
  "code": 2000,
  "message": "投票成功",
  "data": {
    "disputeId": 5001,
    "supportCount": 16,
    "opposeCount": 3,
    "myVote": "SUPPORT"
  }
}
```

### 业务规则

- 纠纷状态必须为 `VOTING` 时才能投票
- 纠纷参与方（投诉人/被投诉人）不能投票
- 重复投票应覆盖之前的投票（或禁止重复投票，取决于产品需求；当前前端无幂等键，倾向于覆盖）
- 管理员可以强制关闭投票期

### 建议后端 DTO

- 请求：`VoteDisputeRequest`
- 响应：`VoteDisputeResponse`

---

## 6. 撤销投票

取消当前用户对某纠纷的投票。

- **URL**: `DELETE /api/disputes/{disputeId}/votes`
- **认证**: 是

### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 纠纷ID |

### 响应

```json
{
  "code": 2000,
  "message": "撤销投票成功",
  "data": {
    "disputeId": 5001,
    "supportCount": 15,
    "opposeCount": 3,
    "myVote": null
  }
}
```

### 业务规则

- 只有之前投过票的用户才能撤销
- 撤销后票数相应减少

### 建议后端 DTO

- 响应：`VoteDisputeResponse`（复用）

---

## 管理员接口

> 来源：`adminApi.js`，需要管理员角色权限。

### 7. 获取纠纷列表（管理员）

管理员分页查看全部纠纷，与用户端 `/api/disputes?scope=all` 不同，此接口可查询全部且不限制与当前用户的关联。

- **URL**: `GET /api/admin/disputes`
- **认证**: 是（管理员）

#### 查询参数

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| status | String | 否 | 纠纷状态筛选：`OPEN` / `VOTING` / `RESOLVED` / `CLOSED` |
| page | int | 否 | 页码，默认 1 |
| pageSize | int | 否 | 每页条数，默认 20 |

#### 响应

返回结构与用户端纠纷列表一致（复用 `DisputePageResponse`），列表项额外包含裁决相关信息：

```json
{
  "code": 2000,
  "message": "获取纠纷列表成功",
  "data": {
    "items": [
      {
        "disputeId": 5001,
        "orderId": 10001,
        "reason": "接单方未按时完成需求内容",
        "status": "VOTING",
        "supportCount": 15,
        "opposeCount": 3,
        "complainantName": "张三",
        "respondentName": "李四",
        "decision": null,
        "adjudicateReason": null,
        "createdDate": "2026-05-26T10:30:00",
        "resolvedDate": null
      }
    ],
    "total": 50,
    "page": 1,
    "pageSize": 20
  }
}
```

#### 建议后端 DTO

- 响应：`DisputePageResponse`（复用，列表项可复用 `DisputeListItemResponse` 并追加 `decision` / `adjudicateReason` 字段）

---

### 8. 查看纠纷详情（管理员）

管理员查看纠纷完整信息，与用户端接口相比不限制访问权限、不需要返回 `myVote`。

- **URL**: `GET /api/admin/disputes/{disputeId}`
- **认证**: 是（管理员）

#### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 纠纷ID |

#### 响应

返回结构与用户端纠纷详情基本一致，额外包含裁决字段：

```json
{
  "code": 2000,
  "message": "获取纠纷详情成功",
  "data": {
    "disputeId": 5001,
    "orderId": 10001,
    "reason": "接单方未按时完成需求内容",
    "images": [10, 11, 12],
    "status": "RESOLVED",
    "supportCount": 15,
    "opposeCount": 3,
    "complainantId": "1001",
    "complainantName": "张三",
    "respondentId": "1002",
    "respondentName": "李四",
    "decision": "EXECUTE",
    "adjudicateReason": "投票结果支持投诉方，接单方未履行约定",
    "createdDate": "2026-05-26T10:30:00",
    "resolvedDate": "2026-05-27T14:00:00"
  }
}
```

#### 建议后端 DTO

- 响应：`DisputeDetailResponse`（追加 `decision`、`adjudicateReason` 字段，不含 `myVote`；或新建 `AdminDisputeDetailResponse`）

---

### 9. 裁定纠纷

管理员对纠纷做出最终裁决。

- **URL**: `POST /api/admin/disputes/{disputeId}/adjudicate`
- **认证**: 是（管理员）

#### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 纠纷ID |

#### 请求体

```json
{
  "decision": "EXECUTE",
  "reason": "投票结果支持投诉方，接单方未履行约定"
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| decision | String | 是 | 裁决结果：`"EXECUTE"`（执行，认定投诉成立）或 `"REJECT"`（驳回，投诉不成立） |
| reason | String | 否 | 裁决理由 |

#### 响应

```json
{
  "code": 2000,
  "message": "裁定完成",
  "data": {
    "disputeId": 5001,
    "status": "RESOLVED",
    "decision": "EXECUTE",
    "resolvedDate": "2026-05-27T14:00:00"
  }
}
```

#### 业务规则

- 纠纷状态必须为 `VOTING` 才能裁定
- `EXECUTE`：执行投诉方诉求（如强制确认订单完成、退款等），同时可能对被投诉方进行信用扣分
- `REJECT`：驳回纠纷，订单恢复正常流程，可能对投诉方进行信用扣分（恶意投诉）
- 裁定后纠纷状态变为 `RESOLVED`

#### 建议后端 DTO

- 请求：`AdjudicateDisputeRequest`
- 响应：`AdjudicateDisputeResponse`

---

## 领域模型建议

### Dispute 聚合根

| 字段 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 主键 |
| orderId | Long | 关联订单 |
| complainantId | Long | 投诉人 |
| respondentId | Long | 被投诉人 |
| reason | String | 投诉原因 |
| images | List\<Long\> | 举证图片 |
| status | DisputeStatus | OPEN → VOTING → RESOLVED |
| decision | AdjudicateDecision | 裁决结果：`EXECUTE` / `REJECT`（裁决后填充） |
| adjudicateReason | String | 裁决理由 |
| createdDate | LocalDateTime | 创建时间 |
| resolvedDate | LocalDateTime | 解决时间 |

### DisputeVote

| 字段 | 类型 | 说明 |
|---|---|---|
| voteId | Long | 主键 |
| disputeId | Long | 关联纠纷 |
| userId | Long | 投票人 |
| voteType | VoteType | SUPPORT / OPPOSE |
| createdDate | LocalDateTime | 投票时间 |

### 状态机

```
OPEN ──(开始投票)──> VOTING ──(管理员裁定)──> RESOLVED
  │
  └──(撤销纠纷)──> CLOSED（可选，用户主动撤销）
```

- `RESOLVED` 状态下附带 `decision`：`EXECUTE` 或 `REJECT`

### Dispute 聚合根

| 字段 | 类型 | 说明 |
|---|---|---|
| disputeId | Long | 主键 |
| orderId | Long | 关联订单 |
| complainantId | Long | 投诉人 |
| respondentId | Long | 被投诉人 |
| reason | String | 投诉原因 |
| images | List\<Long\> | 举证图片 |
| status | DisputeStatus | OPEN → VOTING → RESOLVED / CLOSED |
| createdDate | LocalDateTime | 创建时间 |
| resolvedDate | LocalDateTime | 解决时间 |

### DisputeVote

| 字段 | 类型 | 说明 |
|---|---|---|
| voteId | Long | 主键 |
| disputeId | Long | 关联纠纷 |
| userId | Long | 投票人 |
| voteType | VoteType | SUPPORT / OPPOSE |
| createdDate | LocalDateTime | 投票时间 |

### 状态机

```
OPEN ──(开始投票)──> VOTING ──(管理员解决)──> RESOLVED
  │                    │
  └──(撤销纠纷)──> CLOSED
                       └──(过期?)──> CLOSED
```

### 建议错误码（追加到 ErrorCode）

| 码 | 枚举名 | 消息 |
|---|---|---|
| 40700 | DISPUTE_NOT_FOUND | 纠纷不存在 |
| 40701 | DISPUTE_ACCESS_DENIED | 无权查看该纠纷 |
| 40702 | DISPUTE_ALREADY_EXISTS | 该订单已存在进行中的纠纷 |
| 40703 | DISPUTE_NOT_VOTING | 纠纷当前不在投票阶段 |
| 40704 | DISPUTE_SELF_VOTE | 纠纷参与方不能投票 |
| 40705 | DISPUTE_VOTE_NOT_FOUND | 没有可撤销的投票 |
| 40706 | DISPUTE_NOT_ORDER_PARTY | 非订单参与方，无法发起纠纷 |
| 40750 | DISPUTE_REASON_BLANK | 投诉原因不能为空 |
| 40751 | DISPUTE_REASON_TOO_LONG | 投诉原因长度不能超过500字符 |

### 建议包结构

```
application.dispute
├── dto
│   ├── request
│   │   ├── CreateDisputeRequest.java
│   │   └── VoteDisputeRequest.java
│   └── response
│       ├── CreateDisputeResponse.java
│       ├── DisputeDetailResponse.java
│       ├── DisputeListItemResponse.java
│       ├── DisputePageResponse.java
│       └── VoteDisputeResponse.java
├── service
│   └── DisputeApplicationService.java
└── impl
    └── DisputeApplicationServiceImpl.java

domain.dispute
├── enums
│   ├── DisputeStatus.java
│   └── VoteType.java
├── model
│   ├── Dispute.java
│   └── DisputeVote.java
└── repository
    ├── DisputeRepository.java
    └── DisputeVoteRepository.java

infrastructure.dispute
└── persistence
    ├── MysqlDisputeRepository.java
    └── MysqlDisputeVoteRepository.java

interfaces.dispute
└── DisputeController.java
```
