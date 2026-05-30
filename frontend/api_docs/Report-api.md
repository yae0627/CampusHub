# 举报模块 API 文档

> 本文档根据前端 `reportApi.js` 分析生成，用于指导后端 Controller、ApplicationService、Domain 层开发。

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

## 1. 创建举报

发起对违规内容或用户的举报。

- **URL**: `POST /api/reports`
- **认证**: 是

### 请求体

```json
{
  "targetType": "CONTENT",
  "targetId": 10001,
  "reason": "该内容包含不当言论",
  "images": [10, 11]
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| targetType | String | 是 | 举报目标类型：`"CONTENT"`（内容）、`"USER"`（用户）、`"COMMENT"`（评论） |
| targetId | Long | 是 | 举报目标的ID |
| reason | String | 是 | 举报原因，建议限制 500 字符 |
| images | List\<Long\> | 否 | 举证图片ID列表，来自图片上传接口 |

### 响应

```json
{
  "code": 2000,
  "message": "举报提交成功",
  "data": {
    "reportId": 6001,
    "targetType": "CONTENT",
    "targetId": 10001,
    "status": "PENDING",
    "createdDate": "2026-05-26T10:30:00"
  }
}
```

### 业务规则

- 用户不能举报自己的内容/评论
- 同一用户对同一目标同时只能有一条处理中的举报
- 举报目标必须存在且未被删除

### 建议后端 DTO

- 请求：`CreateReportRequest`
- 响应：`CreateReportResponse`

---

## 管理员接口

> 来源：`adminApi.js`，需要管理员角色权限。

### 2. 获取举报列表（管理员）

管理员分页查看全部举报。

- **URL**: `GET /api/admin/reports`
- **认证**: 是（管理员）

#### 查询参数

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| status | String | 否 | 举报状态筛选：`PENDING` / `APPROVED` / `DISMISSED` |
| page | int | 否 | 页码，默认 1 |
| pageSize | int | 否 | 每页条数，默认 20 |

#### 响应

```json
{
  "code": 2000,
  "message": "获取举报列表成功",
  "data": {
    "items": [
      {
        "reportId": 6001,
        "reporterName": "张三",
        "targetType": "CONTENT",
        "targetId": 10001,
        "reason": "该内容包含不当言论",
        "status": "PENDING",
        "decision": null,
        "adjudicateReason": null,
        "createdDate": "2026-05-26T10:30:00",
        "handledDate": null
      }
    ],
    "total": 30,
    "page": 1,
    "pageSize": 20
  }
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| reportId | Long | 举报ID |
| reporterName | String | 举报人昵称 |
| targetType | String | `CONTENT` / `USER` / `COMMENT` |
| targetId | Long | 被举报目标ID |
| reason | String | 举报原因 |
| status | String | `PENDING` / `APPROVED` / `DISMISSED` |
| decision | String | 裁定结果：`EXECUTE` / `REJECT` |
| adjudicateReason | String | 裁定理由 |
| createdDate | LocalDateTime | 举报时间 |
| handledDate | LocalDateTime | 处理时间 |

#### 建议后端 DTO

- 响应：`ReportPageResponse`（列表项 `ReportListItemResponse`）

---

### 3. 查看举报详情（管理员）

管理员查看举报完整信息。

- **URL**: `GET /api/admin/reports/{reportId}`
- **认证**: 是（管理员）

#### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| reportId | Long | 举报ID |

#### 响应

```json
{
  "code": 2000,
  "message": "获取举报详情成功",
  "data": {
    "reportId": 6001,
    "reporterId": "1001",
    "reporterName": "张三",
    "targetType": "CONTENT",
    "targetId": 10001,
    "reason": "该内容包含不当言论",
    "images": [10, 11],
    "status": "APPROVED",
    "decision": "EXECUTE",
    "adjudicateReason": "经核实内容确实违规，已删除",
    "handlerName": "管理员小王",
    "createdDate": "2026-05-26T10:30:00",
    "handledDate": "2026-05-26T15:00:00"
  }
}
```

#### 建议后端 DTO

- 响应：`ReportDetailResponse`

---

### 4. 裁定举报

管理员对举报做出最终裁决。

- **URL**: `POST /api/admin/reports/{reportId}/adjudicate`
- **认证**: 是（管理员）

#### 路径参数

| 参数 | 类型 | 说明 |
|---|---|---|
| reportId | Long | 举报ID |

#### 请求体

```json
{
  "decision": "EXECUTE",
  "reason": "经核实内容确实违规，已删除"
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| decision | String | 是 | 裁决结果：`"EXECUTE"`（确认违规，执行处罚）或 `"REJECT"`（驳回举报，认定不违规） |
| reason | String | 否 | 裁决理由 |

#### 响应

```json
{
  "code": 2000,
  "message": "裁定完成",
  "data": {
    "reportId": 6001,
    "status": "APPROVED",
    "decision": "EXECUTE",
    "handledDate": "2026-05-26T15:00:00"
  }
}
```

#### 业务规则

- 举报状态必须为 `PENDING` 才能裁定
- `EXECUTE`：确认违规，执行对应处罚（删除内容/封禁用户/删除评论），举报状态变为 `APPROVED`
- `REJECT`：驳回举报，认定目标不违规，举报状态变为 `DISMISSED`
- 同一举报只能裁定一次

#### 建议后端 DTO

- 请求：`AdjudicateReportRequest`
- 响应：`AdjudicateReportResponse`

---

## 领域模型建议

### Report 聚合根

| 字段 | 类型 | 说明 |
|---|---|---|
| reportId | Long | 主键 |
| reporterId | Long | 举报人ID |
| targetType | ReportTargetType | CONTENT / USER / COMMENT |
| targetId | Long | 举报目标ID |
| reason | String | 举报原因 |
| images | List\<Long\> | 举证图片 |
| status | ReportStatus | PENDING → APPROVED / DISMISSED |
| decision | AdjudicateDecision | 裁决结果：`EXECUTE` / `REJECT`（裁定后填充） |
| adjudicateReason | String | 裁决理由 |
| handlerId | Long | 处理人ID（管理员） |
| createdDate | LocalDateTime | 举报时间 |
| handledDate | LocalDateTime | 处理时间 |

### 状态机

```
PENDING ──(EXECUTE 确认违规)──> APPROVED
    │
    └──(REJECT 驳回举报)──> DISMISSED
```

### 建议错误码（追加到 ErrorCode）

| 码 | 枚举名 | 消息 |
|---|---|---|
| 40800 | REPORT_NOT_FOUND | 举报不存在 |
| 40801 | REPORT_ACCESS_DENIED | 无权处理该举报 |
| 40802 | REPORT_DUPLICATE | 您已对该目标提交过举报 |
| 40803 | REPORT_SELF_TARGET | 不能举报自己的内容 |
| 40804 | REPORT_TARGET_NOT_FOUND | 举报目标不存在 |
| 40805 | REPORT_ALREADY_HANDLED | 该举报已处理 |
| 40806 | REPORT_NOT_ADMIN | 非管理员，无权裁定举报 |
| 40850 | REPORT_REASON_BLANK | 举报原因不能为空 |
| 40851 | REPORT_REASON_TOO_LONG | 举报原因长度不能超过500字符 |

### 建议包结构

```
application.report
├── dto
│   ├── request
│   │   ├── CreateReportRequest.java
│   │   └── AdjudicateReportRequest.java
│   └── response
│       ├── CreateReportResponse.java
│       ├── ReportDetailResponse.java
│       ├── ReportListItemResponse.java
│       ├── ReportPageResponse.java
│       └── AdjudicateReportResponse.java
├── service
│   └── ReportApplicationService.java
└── impl
    └── ReportApplicationServiceImpl.java

domain.report
├── enums
│   ├── ReportTargetType.java
│   ├── ReportStatus.java
│   └── AdjudicateDecision.java
├── model
│   └── Report.java
└── repository
    └── ReportRepository.java

infrastructure.report
└── persistence
    └── MysqlReportRepository.java

interfaces.report
└── ReportController.java
```
