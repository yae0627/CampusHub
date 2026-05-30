# CampusHub 内容与评论 API 文档

> 基于 `frontend/src/services/contentApi.js` 和 `frontend/src/services/commentApi.js` 总结，结合后端 Controller 与 DTO 交叉验证。

---

## 通用约定

### 统一响应体 `ApiResponse<T>`

所有接口返回以下 JSON 结构：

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

列表类接口的 `data` 使用统一分页结构：

```json
{
  "items": [ ... ],
  "total": 100,
  "page": 1,
  "pageSize": 10
}
```

### 认证方式

需要登录的接口在请求头中携带：

```
Authorization: Bearer <token>
```

---

## 一、内容接口（ContentController）

**基础路径**: `/api`

### 1. 发布需求

```
POST /api/contents/demands
```

**认证**: 需要（Bearer Token）

**请求体** (`CreateDemandRequest`):

```json
{
  "title": "string (必填，标题)",
  "description": "string (必填，详细描述)",
  "tags": ["string (标签，可选)"],
  "location": "string (地点，可选)",
  "reward": "number (报酬金额，可选，BigDecimal)",
  "deadline": "string (截止时间 ISO 8601，可选)",
  "isNeedAgree": "boolean (是否需要同意，可选)",
  "campus": "string (校区，可选)",
  "imageIds": ["Long (图片资源 ID 列表，可选)"]
}
```

> **注意**: 后端期望字段名为 `description` 和 `isNeedAgree`（参见请求体规范）。前端 `usePublish` 已调整请求 payload 的字段名以保持一致。

**响应体 `data`** (`CreateDemandResponse`):

```json
{
  "contentId": "Long",
  "title": "string",
  "authorId": "Long",
  "status": "string",
  "createdDate": "string (ISO 8601)",
  "images": [
    {
      "imageId": "Long",
      "url": "string",
      "name": "string",
      "size": "Long",
      "mimeType": "string",
      "description": "string",
      "uploadedDate": "string (ISO 8601)"
    }
  ]
}
```

**前端使用位置**: `usePublish.submit()` (发布需求时)

---

### 2. 发布资讯

```
POST /api/contents/information
```

**认证**: 需要（Bearer Token）

**请求体** (`CreateInformationRequest`):

```json
{
  "title": "string (必填，标题)",
  "description": "string (必填，详细描述)",
  "tags": ["string (标签，可选)"],
  "imageIds": ["Long (图片资源 ID 列表，可选)"]
}
```

**响应体 `data`** (`CreateInformationResponse`):

```json
{
  "contentId": "Long",
  "title": "string",
  "authorId": "Long",
  "status": "string",
  "createdDate": "string (ISO 8601)",
  "images": [ /* ImageItemResponse，同上 */ ]
}
```

**前端使用位置**: `usePublish.submit()` (发布资讯时)

---

### 3. 获取需求列表

```
GET /api/contents/demands
```

**认证**: 不需要

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `campus` | `string` | 否 | 校区筛选（如 "鼓楼校区"） |
| `tag` | `string` | 否 | 标签筛选（如 "跑腿"） |
| `sortBy` | `string` | 否 | 排序字段（如 `createdDate`） |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10，最大 20 |

**响应体 `data`** (`DemandPageResponse`):

```json
{
  "items": [
    {
      "contentId": "Long",
      "title": "string",
      "description": "string",
      "authorId": "Long",
      "tags": ["string"],
      "location": "string",
      "reward": "number (BigDecimal)",
      "deadline": "string (ISO 8601)",
      "campus": "string",
      "viewCount": "Long",
      "favoriteCount": "Long",
      "images": [ /* ImageItemResponse */ ],
      "demandStatus": "string",
      "contentStatus": "string",
      "createdDate": "string (ISO 8601)"
    }
  ],
  "total": 100,
  "page": 1,
  "pageSize": 10
}
```

**前端使用位置**: `HomeView.fetchData()`、`useDirectory.fetchDirectoryData()`、`PersonalSpaceView`（通过 `getUserDemands`）

---

### 4. 获取资讯列表

```
GET /api/contents/information
```

**认证**: 不需要

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `tag` | `string` | 否 | 标签筛选 |
| `sortBy` | `string` | 否 | 排序字段 |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10，最大 20 |

**响应体 `data`** (`InformationPageResponse`):

```json
{
  "items": [
    {
      "contentId": "Long",
      "title": "string",
      "description": "string",
      "authorId": "Long",
      "tags": ["string"],
      "viewCount": "Long",
      "favoriteCount": "Long",
      "likeCount": "Long",
      "commentCount": "Long",
      "images": [ /* ImageItemResponse */ ],
      "status": "string",
      "createdDate": "string (ISO 8601)"
    }
  ],
  "total": 100,
  "page": 1,
  "pageSize": 10
}
```

**前端使用位置**: `HomeView.fetchData()`、`useDirectory.fetchDirectoryData()`、`PersonalSpaceView`（通过 `getUserInformation`）

---

### 4.1 获取指定用户发布的需求列表

```
GET /api/users/{userId}/demands
```

**认证**: 不需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 用户ID |

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `campus` | `string` | 否 | 校区筛选 |
| `tag` | `string` | 否 | 标签筛选 |
| `sortBy` | `string` | 否 | 排序字段（reward、deadline 等） |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10，最大 20 |

**响应体 `data`** (`DemandPageResponse`): 同通用需求列表

**前端使用位置**: `PersonalSpaceView.fetchUserSpaceData()`（通过 `userApi.getUserDemands()`）

---

### 4.2 获取指定用户发布的资讯列表

```
GET /api/users/{userId}/information
```

**认证**: 不需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 用户ID |

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `tag` | `string` | 否 | 标签筛选 |
| `sortBy` | `string` | 否 | 排序字段（viewCount、likeCount 等） |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10，最大 20 |

**响应体 `data`** (`InformationPageResponse`): 同通用资讯列表

**前端使用位置**: `PersonalSpaceView.fetchUserSpaceData()`（通过 `userApi.getUserInformation()`）

---

### 5. 获取需求详情

```
GET /api/contents/demands/{contentId}
```

**认证**: 不需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 需求内容 ID |

**响应体 `data`** (`DemandDetailResponse`):

```json
{
  "contentId": "Long",
  "title": "string",
  "description": "string",
  "authorId": "Long",
  "authorName": "string",
  "authorCampus": "string",
  "tags": ["string"],
  "location": "string",
  "reward": "number (BigDecimal)",
  "deadline": "string (ISO 8601)",
  "campus": "string",
  "viewCount": "Long",
  "favoriteCount": "Long",
  "commentCount": "Long",
  "favorited": "boolean (当前登录用户是否已收藏，未登录时为 false)",
  "images": [ /* ImageItemResponse */ ],
  "demandStatus": "string (如 OPEN / IN_PROGRESS / COMPLETED / CANCELLED)",
  "contentStatus": "string (如 PUBLISHED / DELETED)",
  "createdDate": "string (ISO 8601)",
  "updatedDate": "string (ISO 8601)"
}
```

**前端使用位置**: `DemandDetailView.fetchDetail()`

---

### 6. 获取资讯详情

```
GET /api/contents/information/{contentId}
```

**认证**: 不需要

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 资讯内容 ID |

**响应体 `data`** (`InformationDetailResponse`):

```json
{
  "contentId": "Long",
  "title": "string",
  "description": "string",
  "authorId": "Long",
  "authorName": "string",
  "tags": ["string"],
  "viewCount": "Long",
  "favoriteCount": "Long",
  "favorited": "boolean (当前登录用户是否已收藏，未登录时为 false)",
  "likeCount": "Long",
  "commentCount": "Long",
  "images": [ /* ImageItemResponse */ ],
  "status": "string",
  "createdDate": "string (ISO 8601)",
  "updatedDate": "string (ISO 8601)"
}
```

**前端使用位置**: `InformationDetailView.fetchDetail()`

---

### 7. 删除需求

```
DELETE /api/contents/demands/{contentId}
```

**认证**: 需要（Bearer Token，仅作者或管理员可删除）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 需求内容 ID |

**响应体 `data`**: `null`

**前端使用位置**: `DemandDetailView` 删除按钮

---

### 8. 删除资讯

```
DELETE /api/contents/information/{contentId}
```

**认证**: 需要（Bearer Token，仅作者或管理员可删除）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 资讯内容 ID |

**响应体 `data`**: `null`

**前端使用位置**: `InformationDetailView` 删除按钮

---

### 9. 收藏内容

```
POST /api/contents/{contentId}/favorites
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 要收藏的内容 ID |

**响应体 `data`** (`FavoriteResponse`):

```json
{
  "favoriteId": "Long",
  "contentId": "Long",
  "contentType": "string (如 demand / information)",
  "createdDate": "string (ISO 8601)"
}
```

**前端使用位置**: `useContentActions.handleToggleFavorite()`

---

### 10. 取消收藏

```
DELETE /api/contents/{contentId}/favorites
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 要取消收藏的内容 ID |

**响应体 `data`**: `null`

**前端使用位置**: `useContentActions.handleToggleFavorite()`

---

### 11. 点赞资讯

```
POST /api/contents/information/{contentId}/like
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 资讯内容 ID |

**响应体 `data`** (`LikeResponse`):

```json
{
  "contentId": "Long",
  "likeCount": "Long (点赞后最新数量)"
}
```

**前端使用位置**: `useContentActions.handleToggleLike()`

---

### 12. 取消点赞

```
DELETE /api/contents/information/{contentId}/like
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `contentId` | `Long` | 资讯内容 ID |

**响应体 `data`** (`LikeResponse`):

```json
{
  "contentId": "Long",
  "likeCount": "Long (取消后最新数量)"
}
```

**前端使用位置**: `useContentActions.handleToggleLike()`

---

### 13. 获取当前用户收藏列表

```
GET /api/users/favorites
```

**认证**: 需要（Bearer Token）

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `contentType` | `string` | 否 | 内容类型过滤（`demand` / `information`） |
| `sortBy` | `string` | 否 | 排序方式 |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10 |

**响应体 `data`** (`FavoritePageResponse`):

```json
{
  "items": [
    {
      "favoriteId": "Long",
      "contentId": "Long",
      "contentType": "string (demand / information)",
      "title": "string",
      "description": "string",
      "authorId": "Long",
      "authorName": "string",
      "viewCount": "Long",
      "favoriteCount": "Long",
      "status": "string",
      "tags": ["string"],
      "reward": "number (仅需求类型有值)",
      "deadline": "string (仅需求类型有值)",
      "campus": "string (仅需求类型有值)",
      "location": "string (仅需求类型有值)",
      "likeCount": "Long (仅资讯类型有值)",
      "commentCount": "Long (仅资讯类型有值)",
      "contentCreatedDate": "string (ISO 8601)",
      "favoriteCreatedDate": "string (ISO 8601)"
    }
  ],
  "total": 50,
  "page": 1,
  "pageSize": 10
}
```

**前端使用位置**: `useFavorites.fetchFavorites()`、`HomeView.fetchData()`（用于同步收藏状态）、`PersonalSpaceView`

---

### 14. 获取指定用户收藏列表

```
GET /api/users/{userId}/favorites
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 目标用户 ID |

**查询参数**: 同接口 13

**响应体 `data`**: 同接口 13 的 `FavoritePageResponse`

**前端使用位置**: `PersonalSpaceView.fetchUserSpaceData()` 收藏 Tab

---

## 二、评论接口（CommentController）

**基础路径**: `/api/comments`

### 15. 发表评论 / 回复

```
POST /api/comments
```

**认证**: 需要（Bearer Token）

**请求体** (`CreateCommentRequest`):

```json
{
  "targetId": "Long (必填，目标内容 ID)",
  "targetType": "string (必填，目标类型，如 demand / information)",
  "parentCommentId": "Long (可选，回复时填写父评论 ID)",
  "text": "string (必填，评论内容)"
}
```

> **字段名不一致**: 前端 `CommentSection` 发送 `content` / `targetUserName` 字段，后端 DTO 使用 `text` 且无 `targetUserName` 字段。`targetUserName` 可能是前端用于 UI 展示（如 "@某某"），最终不发送到后端，或者后端忽略了多余字段。

**响应体 `data`** (`CreateCommentResponse`):

```json
{
  "commentId": "Long",
  "targetId": "Long",
  "targetType": "string",
  "authorId": "Long",
  "authorName": "string",
  "text": "string",
  "likeCount": "Long (初始为 0)",
  "createdDate": "string (ISO 8601)"
}
```

**前端使用位置**: `CommentSection.addComment()`

---

### 16. 获取评论列表

```
GET /api/comments
```

**认证**: 需要（Bearer Token）

**查询参数**（二选一）:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `targetId` | `Long` | 条件必填 | 目标内容 ID（与 `targetType` 搭配使用） |
| `targetType` | `string` | 条件必填 | 目标类型（`demand` / `information`） |
| `parentCommentId` | `Long` | 条件必填 | 父评论 ID（查回复列表时使用） |
| `page` | `int` | 否 | 页码，默认 1 |
| `pageSize` | `int` | 否 | 每页大小，默认 10 |

> 必须提供 `targetId + targetType` 或 `parentCommentId`，否则后端返回校验错误。

**响应体 `data`** (`CommentPageResponse`):

```json
{
  "items": [
    {
      "commentId": "Long",
      "targetId": "Long",
      "targetType": "string",
      "authorId": "Long",
      "authorName": "string",
      "text": "string",
      "likeCount": "Long",
      "replyCount": "Long",
      "status": "string",
      "createdDate": "string (ISO 8601)",
      "replies": [
        {
          "commentId": "Long",
          "parentCommentId": "Long",
          "authorId": "Long",
          "authorName": "string",
          "text": "string",
          "likeCount": "Long",
          "createdDate": "string (ISO 8601)"
        }
      ]
    }
  ],
  "total": 30,
  "page": 1,
  "pageSize": 10
}
```

> **注意**: 前端 `CommentSection` 使用 `item.parentId` 判断是否为回复，但后端 `CommentListItemResponse` 中评论条目没有 `parentId` 字段，回复项才有 `parentCommentId`。前端对一级评论使用 `.filter((c) => !c.parentId)` 进行过滤，这取决于后端返回的根评论是否带 `parentId: null`。

**前端使用位置**: `CommentSection.fetchComments()`

---

### 17. 点赞评论

```
POST /api/comments/{commentId}/like
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `commentId` | `Long` | 评论 ID |

**响应体 `data`** (`CommentLikeResponse`):

```json
{
  "commentId": "Long",
  "likeCount": "Long (点赞后最新数量)"
}
```

**前端使用位置**: `CommentSection.toggleCommentLike()`

---

### 18. 取消评论点赞

```
DELETE /api/comments/{commentId}/like
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `commentId` | `Long` | 评论 ID |

**响应体 `data`** (`CommentLikeResponse`):

```json
{
  "commentId": "Long",
  "likeCount": "Long (取消后最新数量)"
}
```

**前端使用位置**: `CommentSection.toggleCommentLike()`

---

### 19. 删除评论

```
DELETE /api/comments/{commentId}
```

**认证**: 需要（Bearer Token，仅评论作者或管理员可删除）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `commentId` | `Long` | 评论 ID |

**响应体 `data`**: `null`

---

## 三、前端调用关系总览

| 前端函数 | HTTP 方法 | API 路径 | 调用位置 |
|----------|-----------|----------|----------|
| `createDemand()` | `POST` | `/api/contents/demands` | `usePublish.submit()` |
| `createInformation()` | `POST` | `/api/contents/information` | `usePublish.submit()` |
| `getDemandsList()` | `GET` | `/api/contents/demands` | `HomeView`, `useDirectory`, `PersonalSpaceView` |
| `getInformationList()` | `GET` | `/api/contents/information` | `HomeView`, `useDirectory`, `PersonalSpaceView` |
| `getUserDemands()` | `GET` | `/api/users/{userId}/demands` | `PersonalSpaceView.fetchUserSpaceData()` |
| `getUserInformation()` | `GET` | `/api/users/{userId}/information` | `PersonalSpaceView.fetchUserSpaceData()` |
| `getDemandDetail()` | `GET` | `/api/contents/demands/{id}` | `DemandDetailView` |
| `getInformationDetail()` | `GET` | `/api/contents/information/{id}` | `InformationDetailView` |
| `deleteDemand()` | `DELETE` | `/api/contents/demands/{id}` | `DemandDetailView` |
| `deleteInformation()` | `DELETE` | `/api/contents/information/{id}` | `InformationDetailView` |
| `addFavorite()` | `POST` | `/api/contents/{id}/favorites` | `useContentActions.handleToggleFavorite()` |
| `removeFavorite()` | `DELETE` | `/api/contents/{id}/favorites` | `useContentActions.handleToggleFavorite()` |
| `likeInformation()` | `POST` | `/api/contents/information/{id}/like` | `useContentActions.handleToggleLike()` |
| `unlikeInformation()` | `DELETE` | `/api/contents/information/{id}/like` | `useContentActions.handleToggleLike()` |
| `getMyFavorites()` | `GET` | `/api/users/favorites` | `useFavorites`, `HomeView`, `PersonalSpaceView` |
| `getUserFavorites()` | `GET` | `/api/users/{userId}/favorites` | `PersonalSpaceView` |
| `createComment()` | `POST` | `/api/comments` | `CommentSection.addComment()` |
| `getComments()` | `GET` | `/api/comments` | `CommentSection.fetchComments()` |
| `likeComment()` | `POST` | `/api/comments/{id}/like` | `CommentSection.toggleCommentLike()` |
| `unlikeComment()` | `DELETE` | `/api/comments/{id}/like` | `CommentSection.toggleCommentLike()` |
| `deleteComment()` | `DELETE` | `/api/comments/{id}` | (前端已定义，暂无调用处) |

---

## 四、已知问题与注意事项

1. （已解决） **发布内容时字段名统一**: 前端 `usePublish.submit()` 的 payload 已统一为后端期望的字段名：`content` → `description`，`needApproval` → `isNeedAgree`。

2. （已解决） **需求发布字段映射**: 前端已将 `needApproval` 改为 `isNeedAgree`，与后端 `CreateDemandRequest` 保持一致。

3. （已解决） **评论创建字段名统一**: 前端 `CommentSection` 已调整请求 payload，使用后端期望的字段名：`content` → `text`，移除了 `targetUserName`，使用 `parentCommentId` 表示回复关系。

4. （已解决） **需求/资讯列表 `userId` 过滤**: 后端已新增 REST 端点 `GET /api/users/{userId}/demands` 和 `GET /api/users/{userId}/information`，完整支持按指定用户过滤。前端 `getUserDemands()` / `getUserInformation()` 调用现已生效。

5. （已解决） **收藏状态字段处理**: 后端 `DemandDetailResponse` 和 `InformationDetailResponse` 现已包含 `favorited` 字段。该字段通过关联查询（LEFT JOIN + existsBy）获取当前用户是否收藏该内容，避免N+1问题。前端直接使用该字段判断收藏状态。

6. （已解决） **评论 `parentId` 字段映射**: 前端 `CommentSection` 已改为使用 `parentCommentId` 代替 `parentId`，与后端响应字段保持一致。

7. （已解决） **点赞路径统一**: 前端资讯点赞接口已更正，路径从 `/api/contents/information/{id}/likes` 改为 `/api/contents/information/{id}/like`，与后端 Controller 保持一致。

8. （已解决） **`commentCount` 字段统一**: 后端领域模型 `DemandContent` 和 `InformationContent` 现已统一从父类 `Content` 继承 `commentCount` 字段。`DemandDetailResponse` 新增 `commentCount` 字段，与 `InformationDetailResponse` 保持一致。前端 `DemandDetailView` 现可直接使用从后端返回的真实评论数。
