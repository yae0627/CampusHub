# CampusHub 用户与认证 API 文档

> 基于 `frontend/src/services/userApi.js` 和 `frontend/src/services/authApi.js` 总结，结合后端 Controller 与 DTO 交叉验证。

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

### 认证方式

需要登录的接口在请求头中携带：

```
Authorization: Bearer <token>
```

Token 由登录接口返回，前端存储在 `localStorage` 的 `campushub_token` 中。

---

## 一、认证接口（AuthController）

**基础路径**: `/api/auth`

### 1. 用户注册

```
POST /api/auth/register
```

**认证**: 不需要

**请求体**:

```json
{
  "studentId": "string (必填)",
  "password": "string (必填)",
  "confirmPassword": "string (必填)",
  "nickname": "string (必填)",
  "campus": "string (必填)"
}
```

**响应体 `data`** (`RegisterResponse`):

```json
{
  "userId": "string",
  "studentId": "string",
  "nickname": "string",
  "campus": "string"
}
```

---

### 2. 用户登录

```
POST /api/auth/login
```

**认证**: 不需要

**请求体**:

```json
{
  "studentId": "string (必填)",
  "password": "string (必填)"
}
```

**响应体 `data`** (`LoginResponse`):

```json
{
  "userId": "string",
  "studentId": "string",
  "nickname": "string",
  "campus": "string",
  "token": "string (JWT Bearer Token)"
}
```

> 前端登录成功后自动将 `token` 和用户基本信息（`userId`, `studentId`, `nickname`, `campus`）存入 `localStorage`。

---

### 3. 退出登录

```
POST /api/auth/logout
```

**认证**: 需要（Bearer Token）

**请求体**: 无

**响应体 `data`**: `null`

> 无论后端请求是否成功，前端都会清除本地存储的 token 和用户信息。

---

## 二、用户接口（UserController）

**基础路径**: `/api/users`

### 4. 获取当前用户信息

```
GET /api/users/me
```

**认证**: 需要（Bearer Token）

**请求体**: 无

**响应体 `data`** (`UserProfileResponse`):

```json
{
  "userId": "string",
  "studentId": "string",
  "nickname": "string",
  "campus": "string",
  "email": "string",
  "avatarUrl": "string",
  "identity": "string (如 STUDENT / ADMIN)",
  "status": "string (如 ACTIVE / BANNED)",
  "creditScore": "number (用户信用分，来自信用系统关联查询，不存在时默认 0)",
  "registrationDate": "string (ISO 8601 时间格式)",
  "lastLoginDate": "string (ISO 8601 时间格式)",
  "updatedDate": "string (ISO 8601 时间格式)"
}
```

**前端使用位置**: `useAuth.validateToken()`、`ProfileView.fetchMe()`、`UserManagementView`

---

### 5. 获取指定用户信息

```
GET /api/users/{userId}
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 目标用户 ID |

**请求体**: 无

**响应体 `data`**: 同 [获取当前用户信息](#4-获取当前用户信息) 的 `UserProfileResponse`

**前端封装说明**: `getUserProfile(userId)` 在 `userApi.js:153` 对此接口做了二次封装，返回精简后的对象：

```json
{
  "userId": "string",
  "nickname": "string",
  "identity": "string (默认 "普通用户")",
  "credit": "number (从后端 creditScore 映射，不存在时默认 0)",
  "email": "string",
  "campus": "string"
}
```

**前端使用位置**: `PersonalSpaceView.fetchUserSpaceData()`

---

### 6. 修改个人资料

```
PUT /api/users/{userId}/profile
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 目标用户 ID |

**请求体** (`UpdateUserProfileRequest`):

```json
{
  "nickname": "string (可选)",
  "campus": "string (可选)",
  "email": "string (可选)"
}
```

> **注意**: 本接口仅更新昵称、校区、邮箱。头像更新已独立为专门接口（见下方接口 9）。前端应通过先上传图片获得 `imageId`，然后调用接口 9 更新头像。

**响应体 `data`** (`UpdateUserProfileResponse`):

```json
{
  "userId": "string",
  "studentId": "string",
  "nickname": "string",
  "campus": "string",
  "email": "string",
  "avatarUrl": "string",
  "identity": "string",
  "status": "string",
  "updatedDate": "string (ISO 8601 时间格式)"
}
```

**前端使用位置**: `useProfile.updateProfile()` → `ProfileView.handleSaveProfile()`

---

### 7. 修改密码

```
PUT /api/users/{userId}/password
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 目标用户 ID |

**请求体** (`UpdateUserPasswordRequest`):

```json
{
  "currentPassword": "string (必填，原密码)",
  "newPassword": "string (必填，新密码)",
  "confirmNewPassword": "string (必填，确认新密码)"
}
```

**响应体 `data`**: `null`

**前端使用位置**: `useProfile.changePassword()` → `ProfileView.handleChangePassword()`

---

### 8. 注销账号

```
DELETE /api/users/{userId}
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 要注销的用户 ID（非管理员只能注销自己） |

**请求体**: 无

**响应体 `data`**: `null`

> 后端在注销成功后会立即使当前 token 失效。

**前端使用位置**: `useProfile.deactivateAccount()` → `ProfileView.handleConfirm()`

---

### 9. 更新用户头像

```
PUT /api/users/{userId}/avatar
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `userId` | `Long` | 目标用户 ID |

**请求体** (`UpdateUserAvatarRequest`):

```json
{
  "imageId": "Long (必填，图片资源 ID)"
}
```

**响应体 `data`** (`UpdateUserAvatarResponse`):

```json
{
  "userId": "string",
  "avatarUrl": "string"
}
```

> **推荐工作流**：
> 1. 用户点击个人中心/个人空间的头像，打开头像选择器
> 2. 选择图片文件，前端调用 `POST /api/images` 上传图片（见下方接口）
> 3. 获得 `imageId` 后，调用本接口 (PUT /api/users/{userId}/avatar) 完成头像更新
> 4. 头像选择器会自动重新加载最新头像

**前端使用位置**: `AvatarSelector` 组件 → `useProfile` composable

---

## 三、图片接口（ImageController）

**基础路径**: `/api/images`

### 10. 上传图片

```
POST /api/images
```

**认证**: 需要（Bearer Token）

**请求体** (`UploadImageRequest`):

```json
{
  "fileName": "string (必填，文件名，如 avatar.png)",
  "mimeType": "string (必填，MIME 类型，如 image/png)",
  "size": "number (必填，文件大小，单位字节)",
  "base64Content": "string (必填，base64 编码的文件内容，不包含 data:image/...;base64, 前缀)"
}
```

**响应体 `data`** (`ImageItemResponse`):

```json
{
  "imageId": "number (图片资源 ID，用于后续操作)",
  "url": "string (图片访问 URL)",
  "name": "string (图片名称)",
  "size": "number (文件大小)",
  "mimeType": "string (MIME 类型)",
  "uploadedDate": "string (ISO 8601 时间格式)"
}
```

**前端使用位置**: `AvatarSelector` 组件 → 获得 `imageId` 后用于头像更新

---

### 11. 获取图片信息

```
GET /api/images/{imageId}
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `imageId` | `Long` | 图片资源 ID |

**请求体**: 无

**响应体 `data`**: 同接口 10 的 `ImageItemResponse`

---

### 12. 删除图片

```
DELETE /api/images/{imageId}
```

**认证**: 需要（Bearer Token）

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `imageId` | `Long` | 图片资源 ID |

**请求体**: 无

**响应体 `data`**: `null`

> **说明**: 仅删除上传的图片元数据，不影响已使用该图片 ID 更新的用户头像。

---

## 三、收藏相关（ContentController）

**基础路径**: `/api/users`（由 ContentController 注册）

### 13. 获取当前用户收藏列表

```
GET /api/users/favorites
```

**认证**: 需要（Bearer Token）

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `contentType` | `string` | 否 | 内容类型过滤（如 `demand` / `information`） |
| `sortBy` | `string` | 否 | 排序方式 |
| `page` | `int` | 否 | 页码 |
| `pageSize` | `int` | 否 | 每页大小 |

**请求体**: 无

**响应体 `data`**: 分页对象，包含 `items` 数组。每个收藏项包含 `contentId`、`type` 等字段。

**前端使用位置**: `useFavorites.fetchFavorites()`、`HomeView`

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

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `contentType` | `string` | 否 | 内容类型过滤（如 `demand` / `information`） |
| `sortBy` | `string` | 否 | 排序方式 |
| `page` | `int` | 否 | 页码 |
| `pageSize` | `int` | 否 | 每页大小 |

**请求体**: 无

**响应体 `data`**: 分页对象，结构与接口 13 相同。

**前端使用位置**: `PersonalSpaceView.fetchUserSpaceData()` 的收藏 Tab

---

## 四、前端调用关系总览

| 前端函数 | HTTP 方法 | API 路径 | 调用位置 |
|----------|-----------|----------|----------|
| `login()` | `POST` | `/api/auth/login` | `useAuth.login()` |
| `register()` | `POST` | `/api/auth/register` | `useAuth.register()` |
| `logout()` | `POST` | `/api/auth/logout` | `useAuth.logout()` |
| `getUserMe()` | `GET` | `/api/users/me` | `useAuth.validateToken()`, `ProfileView`, `UserManagementView` |
| `getUserById()` | `GET` | `/api/users/{userId}` | `getUserProfile()` 内部调用 |
| `getUserProfile()` | `GET` | `/api/users/{userId}` | `PersonalSpaceView` |
| `updateUserProfile()` | `PUT` | `/api/users/{userId}/profile` | `updateProfile()` → `useProfile` |
| `changeUserPassword()` | `PUT` | `/api/users/{userId}/password` | `changePassword()` → `useProfile` |
| `deactivateUser()` | `DELETE` | `/api/users/{userId}` | `deactivateAccount()` → `useProfile` |
| `uploadImage()` | `POST` | `/api/images` | `AvatarSelector` 组件 |
| `updateCurrentUserAvatar()` | `PUT` | `/api/users/{userId}/avatar` | `AvatarSelector` 组件（使用上传得到的 imageId） |
| `getMyFavorites()` | `GET` | `/api/users/favorites` | `useFavorites`, `HomeView` |
| `getUserFavorites()` | `GET` | `/api/users/{userId}/favorites` | `PersonalSpaceView` |
| `getUserDemands()` | `GET` | `/api/contents/demands?userId=` | `useDirectory`, `PersonalSpaceView` |
| `getUserInformation()` | `GET` | `/api/contents/information?userId=` | `useDirectory`, `PersonalSpaceView` |

---

## 五、已知问题与注意事项

1. （已解决） **修改密码字段名不一致**: 前端传 `oldPassword` / `confirmPassword`，后端 DTO 使用 `currentPassword` / `confirmNewPassword`。已在前端适配。

2. （已解决） **修改个人资料中的头像**: 前端已创建独立的 `AvatarSelector.vue` 组件用于头像管理。工作流：用户点击头像 → 选择图片 → `POST /api/images` 上传获得 imageId → `PUT /api/users/{userId}/avatar` 更新头像。后端的 `UpdateUserProfileRequest` 不再接收 avatarUrl，只处理 nickname/campus/email。

3. （已解决） **`GET /api/users/{userId}/favorites` 端点缺失**: 已在后端 ContentController 中新增 `GET /api/users/{userId}/favorites` 端点，对应的应用服务方法为 `ContentApplicationService.listUserFavorites()`。前端 `getUserFavorites()` 现在可正常调用此接口。

4. （已解决） **`credit` 字段**: 前端 `getUserProfile()` 封装中使用了 `credit` 字段。后端已在 `UserProfileResponse` 中添加 `creditScore` 字段，通过 `CreditRepository` 的关联查询实现。当用户无信用记录时，`creditScore` 默认为 0。
