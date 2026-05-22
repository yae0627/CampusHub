# CampusHub 后端工作流文档

> **负责范围**：用户基座、共享社区与公共交互流水线
>
> **负责人**：张苏楠（架构负责人）
>
> **文档版本**：v1.0 | 2026-05-22

---

## 目录

1. [项目概述](#1-项目概述)
2. [架构定位](#2-架构定位)
3. [认证与用户域 (User & Auth)](#3-认证与用户域-user--auth)
4. [资讯互动域 (InformationContent)](#4-资讯互动域-informationcontent)
5. [多级互动域 (Comment)](#5-多级互动域-comment)
6. [媒体基座域 (Image)](#6-媒体基座域-image)
7. [跨域交互与事件流](#7-跨域交互与事件流)
8. [数据库表结构](#8-数据库表结构)
9. [错误码汇总](#9-错误码汇总)
10. [实施顺序与依赖](#10-实施顺序与依赖)

---

## 1. 项目概述

CampusHub 是一个校园互助服务平台，采用 **Spring Boot 3 + Vue 3 + MySQL** 技术栈，整体架构为**单体分层架构（Layered Monolithic Architecture）**，在核心业务模块中引入 **DDD 领域驱动设计**与**事件驱动机制**。

### 1.1 业务背景

大学校园内存在大量碎片化互助需求（快递代取、二手交易、失物招领、学习咨询等），目前缺乏统一且具信任机制的平台。CampusHub 通过集中的 Web 平台提高信息匹配效率并建立校园互助信任体系。

### 1.2 我的职责范围

本工作流覆盖四个后端领域，构成系统的**用户基座**与**公共交互流水线**：

| 域 | 定位 | 关键挑战 |
|---|---|---|
| **User & Auth** | 用户基座 —— 身份认证与账号生命周期 | 学号唯一性校验、JWT 鉴权上下文、状态机控制 |
| **InformationContent** | 共享社区 —— 非交易类内容 CRUD | 单表多态设计（与 DemandContent 共享 contents 表） |
| **Comment** | 公共交互 —— 全平台评论系统 | 无限级树状递归导航算法 |
| **Image** | 媒体基座 —— 统一图片管理 | Base64 上传、跨域关联、物理擦除 |

---

## 2. 架构定位

### 2.1 分层职责

```
┌─────────────────────────────────────────────┐
│  Interface Layer (Controller)               │
│  入参校验 · Token 提取 · DTO 转换 · 统一响应  │
├─────────────────────────────────────────────┤
│  Application Layer (ApplicationService)     │
│  参数校验 · 流程编排 · 事务边界 · 事件发布    │
├─────────────────────────────────────────────┤
│  Domain Layer (DomainService + Entity)      │
│  核心业务规则 · 状态转换 · 领域行为          │
├─────────────────────────────────────────────┤
│  Infrastructure Layer (Repository + JPA)    │
│  数据持久化 · 查询优化 · 技术支撑             │
└─────────────────────────────────────────────┘
```

### 2.2 四个域的依赖关系

```
Image ◄── User ──► Content(InformationContent)
                    ▲
                    │
Image ◄───────── Comment
```

- **User** 是最底层基座，被 InformationContent 和 Comment 依赖
- **Comment** 依赖 User（作者信息），通过 `CommentTargetType` 枚举关联到 Content 和 Dispute
- **Image** 是公共基础设施，被 User（头像）、Content（附图）、Comment（无直接关联）跨域引用
- 所有域不直接调用其他域的 Service，通过 Repository 接口查询和领域事件通信

### 2.3 统一响应格式

```json
{
  "code": 2000,
  "message": "操作成功",
  "data": { ... }
}
```

- 成功：`code = 2000`
- 错误：`code = 4xxxx`（各域独立编码段）
- Token 相关：`40100-40103`
- 用户状态：`40110-40112`

---

## 3. 认证与用户域 (User & Auth)

### 3.1 域内类结构

```
domain/user/
├── entity/
│   ├── User.java            ← 用户实体（核心属性 + 状态行为）
│   └── Favorite.java        ← 收藏关系实体
├── repository/
│   ├── UserRepository.java  ← 用户持久化接口
│   └── FavoriteRepository.java ← 收藏持久化接口
└── service/
    ├── AuthService.java     ← 认证领域服务（注册/登录/登出/密码）
    └── UserService.java     ← 用户领域服务（资料/状态/查询）
```

### 3.2 枚举定义

| 枚举 | 值 | 用途 |
|---|---|---|
| `Campus` | `GULOU`, `PUKOU`, `XIANLIN`, `SUZHOU` | 校区 |
| `UserStatus` | `NORMAL`, `BANNED`, `LOCKED`, `DEACTIVATED` | 用户状态 |
| `Identity` | `REGULAR`, `HIGH_CREDIT`, `ADMIN` | 用户身份 |

### 3.3 User 实体的状态约束

| 状态 | 可登录 | 可发布需求 | 可接单 | 可评论 |
|---|---|---|---|---|
| `NORMAL` | Y | Y | Y | Y |
| `BANNED` | N | N | N | N |
| `LOCKED` | Y | N | N | N |
| `DEACTIVATED` | N | N | N | N |

`User` 实体提供对应判断方法：`canLogin()`, `canPublishDemand()`, `canAcceptOrder()`, `canComment()`。

### 3.4 工作流一：用户注册

```
┌──────────┐    POST /api/auth/register     ┌──────────────┐
│  前端     │ ──────────────────────────────▶│  Controller   │
│ 注册页面   │                                │ AuthController │
└──────────┘                                └──────┬───────┘
                                                   │
                                          ┌────────▼──────────┐
                                          │ Application       │
                                          │ AuthAppService    │
                                          │ 校验: 必填字段      │
                                          │ 校验: 学号格式      │
                                          │ 校验: 密码强度      │
                                          │ 校验: 两次密码一致   │
                                          └────────┬──────────┘
                                                   │
                                          ┌────────▼──────────┐
                                          │ Domain            │
                                          │ AuthService       │
                                          │ 1. existsByStudentId│
                                          │ 2. encodePassword │
                                          │ 3. 创建 User 实体  │
                                          │ 4. save(user)     │
                                          └────────┬──────────┘
                                                   │
                                          ┌────────▼──────────┐
                                          │ Repository        │
                                          │ UserRepository    │
                                          │ INSERT INTO users │
                                          └──────────────────┘
```

**校验规则**：
- `studentId`：必填，9 位数字格式
- `password`：最少 8 位，包含两种及以上字符类型（大小写字母、数字、特殊字符）
- `confirmPassword`：必须与 password 完全一致
- `nickname`：必填
- `campus`：必填，必须为有效枚举值

**错误码**：

| code | message | 枚举名 |
|---|---|---|
| 40152 | 账户已存在 | `AUTH_STUDENT_ID_EXISTS` |
| 40153 | 密码不匹配 | `AUTH_PASSWORD_MISMATCH` |
| 40154 | 输入不能为空 | `AUTH_REGISTER_INPUT_BLANK` |
| 40155 | 学号格式错误 | `VALIDATION_STUDENT_ID_FORMAT` |
| 40156 | 密码不符合要求 | `VALIDATION_PASSWORD_WEAK` |

**后置条件**：用户创建成功，credit 表自动初始化（信用分 100，等级 HIGH），返回 `userId`。

### 3.5 工作流二：用户登录

```
┌──────────┐    POST /api/auth/login        ┌──────────────┐
│  前端     │ ──────────────────────────────▶│ Controller    │
│ 登录页面   │                                │ AuthController│
└──────────┘                                └──────┬───────┘
                                                   │
                                          ┌────────▼──────────┐
                                          │ Domain            │
                                          │ AuthService       │
                                          │ 1. findByStudentId│
                                          │ 2. canLogin()     │
                                          │ 3. validatePassword│
                                          │ 4. generateToken  │
                                          │ 5. recordLogin    │
                                          └────────┬──────────┘
                                                   │
                                          ┌────────▼──────────┐
                                          │ 返回 JWT Token     │
                                          │ + 用户基本信息      │
                                          └──────────────────┘
```

**校验规则**：
- 学号不存在 → `40150` 请输入正确的学号或密码（不泄露具体原因）
- 密码错误 → `40150` 同上
- 用户被封禁 → `40112` 该账户已被封禁
- 用户已注销 → `40110` 未找到该用户
- 学号或密码为空 → `40151` 输入不能为空

**后置条件**：更新 `last_login_date`，返回 JWT Token（包含 userId、identity、campus）。

### 3.6 Token 鉴权机制

所有需要登录态的接口，在 Controller 层统一校验：

```
Authorization: Bearer <token>
    │
    ├── Token 缺失   → 40101 (AUTH_TOKEN_MISSING)
    ├── Token 无效   → 40100 (AUTH_TOKEN_INVALID)
    ├── Token 过期   → 40102 (AUTH_TOKEN_EXPIRED)
    └── Token 已登出 → 40103 (AUTH_TOKEN_REVOKED)
```

**实现要点**：
- 登录时生成 JWT，存入用户 ID、身份、校区
- 登出时将 Token 加入 Redis/内存黑名单
- Controller 从 `SecurityContextHolder` 提取当前用户 ID 传递给下游

**鉴权上下文接口契约**（供其他域使用）：

```java
// 获取当前登录用户ID
Long getCurrentUserId();

// 获取当前用户身份
Identity getCurrentUserIdentity();
```

### 3.7 工作流三：个人资料管理

#### 3.7.1 获取个人资料 (GET /api/users/me, GET /api/users/{userId})

```
Controller → Application → Domain UserService → UserRepository.findById()
                                                      │
                                          校验: exists? status?
                                                      │
                                          返回 UserProfileResponse
```

#### 3.7.2 更新个人资料 (PUT /api/users/{userId}/profile)

```
Controller → Application → Domain UserService
                               │
                               ├── 校验: 是否是本人操作?
                               ├── user.updateProfile(nickname, campus, email)
                               └── UserRepository.save(user)
```

**可更新字段**：nickname, campus, email

#### 3.7.3 更新头像 (PUT /api/users/{userId}/avatar)

```
Controller → Application → Domain UserService
                               │
                               ├── 校验 imageId 有效
                               ├── user.updateAvatar(avatarUrl)
                               └── UserRepository.save(user)
```

#### 3.7.4 修改密码 (PUT /api/users/{userId}/password)

```
Controller → Application → Domain AuthService
                               │
                               ├── 校验旧密码正确
                               ├── 校验新密码强度
                               ├── 校验两次新密码一致
                               ├── encodePassword(newPassword)
                               ├── user.changePassword(newHash)
                               └── UserRepository.save(user)
```

**错误码**：

| code | message | 枚举名 |
|---|---|---|
| 40156 | 密码不符合要求 | `VALIDATION_PASSWORD_WEAK` |
| 40159 | 旧密码错误 | `AUTH_OLD_PASSWORD_INCORRECT` |
| 40160 | 新输入的两次密码不匹配 | `AUTH_NEW_PASSWORD_MISMATCH` |

#### 3.7.5 账户注销 (DELETE /api/users/{userId})

```
Controller → Application → Domain AuthService
                               │
                               ├── 校验用户存在且状态正常
                               ├── user.deactivateAccount() → DEACTIVATED
                               ├── invalidateToken(token)
                               └── UserRepository.save(user)
```

### 3.8 工作流四：管理员用户管理

#### 3.8.1 用户列表查询 (GET /api/admin/users)

支持参数：`keyword`（学号/昵称模糊搜索）、`status`（状态筛选）、`page`、`pageSize`

#### 3.8.2 用户状态变更 (PATCH /api/admin/users/{userId}/status)

```
Controller → Application → Domain UserService
                               │
                               ├── 校验管理员权限
                               ├── user.changeStatus(newStatus)
                               └── UserRepository.save(user)
```

**状态转换规则**：
- `NORMAL → BANNED`：封禁用户（需填写原因）
- `BANNED → NORMAL`：解封用户

### 3.9 UserRepository 接口契约

```java
interface UserRepository {
    User findByStudentId(String studentId);     // 按学号查找
    User findById(Long userId);                 // 按ID查找
    void save(User user);                       // 保存/更新
    boolean existsByStudentId(String studentId);// 学号是否存在
    Page<User> findByStatusAndIdentity(...);    // 管理员分页查询
}
```

> 这是静态接口契约，供 InformationContent、Comment 等域通过 `findById` 获取用户信息（如作者昵称），不直接依赖 UserService。

---

## 4. 资讯互动域 (InformationContent)

### 4.1 域内类结构

```
domain/content/
├── entity/
│   ├── Content.java              ← 抽象父类（公共属性）
│   ├── DemandContent.java        ← 需求子类（Order 域负责）
│   ├── InformationContent.java   ← 资讯子类（本域负责）
│   └── InformationLike.java      ← 资讯点赞实体
├── repository/
│   ├── ContentRepository.java
│   ├── FavoriteRepository.java
│   └── InformationLikeRepository.java
└── service/
    └── ContentDomainService.java
```

### 4.2 单表多态设计

`contents` 表通过 `content_type` 字段区分 `DEMAND` 和 `INFORMATION`：

```
contents 表
├── 公共字段 (所有类型共用)
│   ├── content_id, content_type, author_id
│   ├── title, description, tags (JSON)
│   ├── view_count, favorite_count
│   ├── status (DRAFT/PUBLISHED/DELETED)
│   └── created_date, updated_date
│
├── DEMAND 特有字段 (INFORMATION 时为 NULL)
│   ├── campus, location, reward, deadline
│   ├── is_need_agree, demand_status
│
└── INFORMATION 特有字段 (DEMAND 时为 NULL)
    ├── like_count, comment_count
```

**约束**：
- DEMAND 行：demand_status NOT NULL，like_count/comment_count 恒为 0
- INFORMATION 行：demand_status IS NULL，campus/location/reward/deadline 为 NULL
- 查询时通过 `content_type` 过滤，应用程序返回对应 DTO

### 4.3 枚举定义

| 枚举 | 值 | 用途 |
|---|---|---|
| `ContentType` | `DEMAND`, `INFORMATION` | 内容类型 |
| `ContentStatus` | `DRAFT`, `PUBLISHED`, `DELETED` | 内容状态 |

### 4.4 工作流一：发布资讯

```
POST /api/contents/information
Body: { title, description, tags, imageIds }

Controller (ContentController)
    │ 1. 校验 Token
    │ 2. 解析请求体
    ▼
Application (ContentApplicationService)
    │ 1. 校验 title 非空且 ≤100字符
    │ 2. 校验 description 非空且 ≤1000字符
    │ 3. 调用 Domain Service
    ▼
Domain (ContentDomainService)
    │ 1. 创建 InformationContent 实体
    │ 2. information.publish() → status = PUBLISHED
    │ 3. ContentRepository.saveInformation(information)
    │ 4. 如果有 imageIds → 关联到 content_images 表
    │ 5. 返回 CreateInformationResponse
    ▼
Repository → INSERT INTO contents (content_type='INFORMATION', ...)
```

**校验规则**：

| 条件 | code | 枚举名 |
|---|---|---|
| 标题为空 | 40250 | `CONTENT_TITLE_BLANK` |
| 标题 >100字符 | 40251 | `CONTENT_TITLE_TOO_LONG` |
| 描述为空 | 40252 | `CONTENT_DESCRIPTION_BLANK` |
| 描述 >1000字符 | 40253 | `CONTENT_DESCRIPTION_TOO_LONG` |

### 4.5 工作流二：获取资讯列表

```
GET /api/contents/information?tag={tag}&sortBy={sortBy}&page={page}&pageSize={pageSize}

Controller → Application → Domain → ContentRepository.findInformation(query)
                                         │
                                         SELECT * FROM contents
                                         WHERE content_type = 'INFORMATION'
                                           AND status = 'PUBLISHED'
                                           AND (tag 筛选)
                                         ORDER BY {sortBy}
                                         LIMIT {pageSize} OFFSET ...
```

**排序方式**：`createdDate`（默认）、`viewCount`、`likeCount`
**分页约束**：page 从 1 开始，pageSize 最大 20

### 4.6 工作流三：获取资讯详情

```
GET /api/contents/information/{contentId}

Controller → Application → Domain
    │ 1. ContentRepository.findInformationById(contentId)
    │ 2. 校验 content 存在且 status != DELETED
    │ 3. incrementViewCount()  ← 浏览量 +1
    │ 4. 查询作者信息（UserRepository.findById(authorId)）
    │ 5. 查询关联图片（content_images + images）
    │ 6. 返回 InformationDetailResponse
```

**不需登录即可查看**，但浏览量增加逻辑在 Domain 层执行。

### 4.7 工作流四：删除资讯

```
DELETE /api/contents/information/{contentId}

Controller → Application → Domain
    │ 1. 校验 content 存在
    │ 2. 校验是作者本人
    │ 3. 校验 status != DELETED
    │ 4. information.delete() → status = DELETED
    │ 5. ContentRepository.saveInformation(information)
```

### 4.8 工作流五：资讯点赞/取消点赞

```
POST   /api/contents/information/{contentId}/like     ← 点赞
DELETE /api/contents/information/{contentId}/like     ← 取消点赞
```

**点赞流程**：
```
Domain ContentService
    │ 1. 校验资讯存在且 PUBLISHED
    │ 2. 校验用户未点赞（查 information_likes 唯一约束）
    │ 3. INSERT INTO information_likes (user_id, content_id)
    │ 4. information.incrementLikeCount()
    │ 5. UPDATE contents SET like_count = like_count + 1
    │ 6. 返回 { contentId, likeCount }
```

**取消点赞流程**：同理反向操作，`decrementLikeCount()`。

**防重机制**：`information_likes` 表的 `UNIQUE KEY (user_id, content_id)` 保证同一用户对同一资讯只能点赞一次。

### 4.9 工作流六：收藏/取消收藏

```
POST   /api/contents/{contentId}/favorites     ← 收藏
DELETE /api/contents/{contentId}/favorites     ← 取消收藏
```

收藏适用于所有内容类型（DEMAND + INFORMATION），由 `favorites` 表管理。
`content_type` 字段区分类型，`UNIQUE KEY (user_id, content_id)` 防重。

### 4.10 ContentRepository 接口契约

```java
interface ContentRepository {
    Optional<InformationContent> findInformationById(Long contentId);
    List<InformationContent> findInformation(InformationListQuery query);
    long countInformation(InformationListQuery query);
    void saveInformation(InformationContent information);
    void deleteById(Long contentId);
    boolean existsById(Long contentId);
}
```

---

## 5. 多级互动域 (Comment)

### 5.1 域内类结构

```
domain/content/  ← Comment 属于 Content 域的子模块
├── entity/
│   ├── Comment.java          ← 评论实体
│   └── CommentLike.java      ← 评论点赞实体
├── repository/
│   ├── CommentRepository.java
│   └── CommentLikeRepository.java
└── service/
    └── CommentDomainService.java
```

### 5.2 枚举定义

| 枚举 | 值 | 用途 |
|---|---|---|
| `CommentTargetType` | `CONTENT`, `DISPUTE` | 评论目标类型 |
| `CommentStatus` | `ACTIVE`, `DELETED` | 评论状态 |

### 5.3 核心挑战：无限级树状评论递归导航算法

#### 数据模型

```
comments 表
├── comment_id (PK)
├── target_type: CONTENT | DISPUTE
├── target_id: 目标内容/纠纷的 ID
├── author_id: 评论者
├── parent_comment_id: 父评论 ID (NULL = 顶层评论)
├── text: 评论内容
├── like_count: 点赞数
├── status: ACTIVE | DELETED
└── created_date, updated_date
```

**树形结构**：
```
顶层评论 A (parent_comment_id = NULL)
├── 回复 B (parent_comment_id = A)
│   ├── 回复 D (parent_comment_id = B)
│   └── 回复 E (parent_comment_id = B)
├── 回复 C (parent_comment_id = A)
│   └── 回复 F (parent_comment_id = C)
顶层评论 G (parent_comment_id = NULL)
```

#### 查询策略（两种模式）

**模式一：按目标查询一級评论**

```
GET /api/comments?targetId={id}&targetType={targetType}&page={page}&pageSize={pageSize}

查询：
SELECT * FROM comments
WHERE target_type = ? AND target_id = ? AND parent_comment_id IS NULL
  AND status = 'ACTIVE'
ORDER BY created_date DESC
LIMIT ? OFFSET ?
```

**模式二：按父评论查询子回复**

```
GET /api/comments?parentCommentId={parentId}&page={page}&pageSize={pageSize}

查询：
SELECT * FROM comments
WHERE parent_comment_id = ? AND status = 'ACTIVE'
ORDER BY created_date ASC
LIMIT ? OFFSET ?
```

#### 递归导航算法设计

前端通过逐步展开的方式实现无限级树状导航：

```
1. 加载顶层评论列表（parent_comment_id IS NULL）
2. 每条评论显示 replyCount（该评论的子评论数）
3. 用户点击"查看回复" → 前端请求 parentCommentId={该评论ID}
4. 递归：子评论也可能有子评论，同样方式展开
```

**后端提供的支持**：
- 每条评论返回 `replyCount`（`SELECT COUNT(*) FROM comments WHERE parent_comment_id = ?`）
- 前端按需加载，后端不递归构建整棵树（避免 N+1 问题）

**回复计数维护**：可在 Comment 实体中维护 `replyCount` 字段（类比 `likeCount`），或在查询时实时计算。建议实时计算以保证准确性。

### 5.4 工作流一：发表评论

```
POST /api/comments
Body: { targetId, targetType, parentCommentId?, text }

Controller → Application → Domain CommentService
    │ 1. 校验 text 非空且 ≤500字符
    │ 2. 校验 targetType 为 CONTENT 或 DISPUTE
    │ 3. 如果 targetType = CONTENT: 校验内容存在且 PUBLISHED
    │ 4. 如果 targetType = DISPUTE: 校验纠纷存在（预留接口）
    │ 5. 如果 parentCommentId != null: 校验父评论存在且为同 target
    │ 6. 创建 Comment 实体
    │ 7. CommentRepository.save(comment)
    │
    │ 如果是回复 → 更新父评论 replyCount (可选)
    │ 如果是内容评论 → 更新 contents.comment_count +1
    │
    │ 领域事件(预留): CommentRepliedEvent → Message 域发送通知
    ▼
返回 CreateCommentResponse (含作者昵称、头像)
```

**校验规则**：

| 条件 | code | 枚举名 |
|---|---|---|
| 评论内容为空 | 40270 | `COMMENT_CONTENT_BLANK` |
| 评论内容 >500字符 | 40271 | `COMMENT_CONTENT_TOO_LONG` |

### 5.5 工作流二：获取评论列表

```
GET /api/comments?contentId={contentId}              ← 按内容查询
GET /api/comments?disputeId={disputeId}              ← 按纠纷查询
GET /api/comments?parentCommentId={parentCommentId}  ← 按父评论查子回复
```

**查询约束**：
- `contentId` 和 `disputeId` 互斥，只能提供一个
- 按内容/纠纷查：只返回顶层评论（`parent_comment_id IS NULL`）
- 按父评论查：返回该评论的直接子回复

**响应结构**：Comment 直接内嵌作者信息（昵称、头像 URL），前端无需额外查询用户。

### 5.6 工作流三：删除评论

```
DELETE /api/comments/{commentId}

Controller → Application → Domain CommentService
    │ 1. 校验评论存在
    │ 2. 校验是评论作者本人（或管理员）
    │ 3. comment.delete() → status = DELETED
    │ 4. CommentRepository.save(comment)
    │ 5. 如果有子回复：保留子回复（parent的外键 SET NULL 由数据库处理）
    │
    │ 如果是对内容的评论 → 更新 contents.comment_count -1
    ▼
```

**注意**：删除评论不物理删除，仅标记 `status = DELETED`。前端展示时替换为"该评论已删除"。子评论不会被级联删除（`ON DELETE SET NULL`）。

### 5.7 工作流四：评论点赞/取消点赞

```
POST   /api/comments/{commentId}/like     ← 点赞
DELETE /api/comments/{commentId}/like     ← 取消点赞
```

与资讯点赞逻辑相同，通过 `comment_likes` 表管理，`UNIQUE KEY (comment_id, user_id)` 防重。

### 5.8 CommentTargetType.DISPUTE 契约预留

Comment 域为纠纷域预留 `CommentTargetType.DISPUTE` 枚举值：

```java
public enum CommentTargetType {
    CONTENT,   // 内容评论（当前实现）
    DISPUTE    // 纠纷评论（预留，供 Dispute 域使用）
}
```

**契约约束**：
- Dispute 域调用评论功能时，传 `targetType = DISPUTE`, `targetId = disputeId`
- Comment 域不直接依赖 Dispute 实体，仅通过 `targetId` 关联
- 发表纠纷评论前，Comment Service 调用方需自行校验纠纷存在性

### 5.9 CommentRepository 接口契约

```java
interface CommentRepository {
    Optional<Comment> findById(Long commentId);
    List<Comment> findTopLevelByTarget(Long targetId, String targetType, int page, int pageSize);
    List<Comment> findRepliesByParentId(Long parentCommentId, int page, int pageSize);
    long countTopLevelByTarget(Long targetId, String targetType);
    long countRepliesByParentId(Long parentCommentId);
    void save(Comment comment);
    void deleteById(Long commentId);
    boolean existsById(Long commentId);
}
```

---

## 6. 媒体基座域 (Image)

### 6.1 域内类结构

```
domain/common/  ← Image 是公共基础设施，位于 common 包
├── entity/
│   └── Image.java              ← 图片元数据实体
├── repository/
│   └── ImageRepository.java
└── service/
    └── ImageDomainService.java
```

### 6.2 Image 实体

```java
class Image {
    Long imageId;           // 图片唯一标识
    Long uploaderId;        // 上传者ID → users.user_id
    String url;             // 物理存储路径/URL
    String name;            // 原始文件名
    Long size;              // 文件大小(字节)
    String mimeType;        // MIME类型 (image/jpeg, image/png, ...)
    String description;     // 图片描述(可选)
    LocalDateTime createdDate; // 上传时间
}
```

### 6.3 设计原则

Image 域是**全系统统一的图片管理基座**，对外屏蔽文件存储细节，仅交付稳定的 `imageId`。其他业务域只关联 `imageId`，不感知文件路径、存储方式。

### 6.4 工作流：图片上传 (Base64)

```
POST /api/images
Body: { fileName, mimeType, size, base64Content }

Controller (ImageController)
    │ 1. 校验 Token
    │ 2. 解析请求体
    ▼
Application (ImageApplicationService)
    │ 1. 校验 mimeType 以 "image/" 开头
    │ 2. 校验 size ≤ 10MB (10 * 1024 * 1024)
    │ 3. 调用 Domain Service
    ▼
Domain (ImageDomainService)
    │ 1. Base64 解码为字节流
    │ 2. 生成唯一文件名 (UUID + 原始扩展名)
    │ 3. 写入文件存储 (本地磁盘 / OSS)
    │ 4. 构建 url 路径
    │ 5. 创建 Image 实体
    │ 6. ImageRepository.save(image)
    │ 7. 返回 ImageItemResponse { imageId, url, name, size, mimeType }
    ▼
返回 imageId → 前端后续业务接口中使用
```

**校验规则**：

| 条件 | code | 枚举名 |
|---|---|---|
| 非 image/* 类型 | 40400 | `IMAGE_TYPE_INVALID` |
| 文件大小 >10MB | 40401 | `IMAGE_SIZE_EXCEEDED` |
| Base64 解码失败 | 40402 | `IMAGE_DECODE_FAILED` |

**Base64 解码流程**：
```
base64Content → 去前缀(data:image/...;base64,) → Base64.getDecoder() → byte[]
→ 校验魔数(JPEG: FF D8, PNG: 89 50 4E 47, GIF: 47 49 46)
→ 写入磁盘
```

### 6.5 工作流：图片关联到业务对象

图片上传与业务关联是**两步操作**：

```
第一步: POST /api/images → 得到 imageId
第二步: POST /api/contents/information → Body 中携带 imageIds: [1, 2, 3]
        ↓
        ContentDomainService → INSERT INTO content_images (content_id, image_id, display_order)
```

**关联表设计**：

| 表名 | 用途 | 唯一约束 |
|---|---|---|
| `content_images` | 内容 ↔ 图片 | `(content_id, image_id)` |
| `dispute_images` | 纠纷 ↔ 图片 | `(dispute_id, image_id)` |
| `report_images` | 举报 ↔ 图片 | `(report_id, image_id)` |

`display_order` 字段控制图片展示顺序。

### 6.6 工作流：图片删除 (物理擦除)

```
DELETE /api/images/{imageId}
权限: 上传者本人 或 管理员

Controller → Application → Domain ImageService
    │ 1. 校验图片存在
    │ 2. 校验权限 (uploaderId == currentUserId 或 ADMIN)
    │
    │ 3. 物理擦除流程:
    │    ├── 查询所有关联表 (content_images, dispute_images, report_images)
    │    ├── 删除所有关联记录 (CASCADE DELETE)
    │    ├── 物理删除文件 (Files.deleteIfExists(path))
    │    └── 删除 images 表记录
    │
    │ 4. 如果图片被用作用户头像:
    │    └── 将 users.avatar_url 置为 NULL / 默认头像
    ▼
```

### 6.7 ImageRepository 接口契约

```java
interface ImageRepository {
    Optional<Image> findById(Long imageId);
    void save(Image image);
    void deleteById(Long imageId);
    List<Image> findByUploaderId(Long uploaderId, int page, int pageSize);
}
```

---

## 7. 跨域交互与事件流

### 7.1 四个域之间的数据流

```
                       ┌──────────────┐
                       │    Image     │
                       │  (媒体基座)   │
                       └──────┬───────┘
                              │ imageId
              ┌───────────────┼───────────────┐
              ▼               ▼               ▼
       ┌──────────┐   ┌──────────────┐   ┌──────────┐
       │   User   │   │ Information  │   │ Comment  │
       │ (用户基座) │   │   Content    │   │ (公共交互) │
       └────┬─────┘   └──────┬───────┘   └─────┬────┘
            │                │                  │
            │    userId       │    contentId     │   targetType
            │                │                  │   = CONTENT
            ▼                ▼                  │
       ┌────────────────────────────┐           │
       │  其他域 (Order, Review,    │◄──────────┘
       │  Credit, Dispute, Message) │  CommentTargetType
       └────────────────────────────┘  = DISPUTE (预留)
```

### 7.2 静态接口契约

| 提供方 | 契约接口 | 使用方 | 用途 |
|---|---|---|---|
| User | `UserRepository.findById(userId)` | InformationContent, Comment | 获取作者昵称、头像 |
| Image | `ImageRepository.findById(imageId)` | User, Content | 验证图片有效性、获取 URL |
| Content | `ContentRepository.existsById(contentId)` | Comment | 验证评论目标存在 |

### 7.3 事件驱动预留点

本工作流涉及的域主要为**被动提供数据**的角色，主动发布事件场景较少：

| 事件 | 发布方 | 订阅方 | 优先级 |
|---|---|---|---|
| `CommentRepliedEvent` | Comment | Message (通知被回复者) | P2 预留 |
| `UserAvatarUpdatedEvent` | User | 无（本地处理） | - |

实现方式：Spring Event (`ApplicationEventPublisher`)，同步发布。

---

## 8. 数据库表结构

### 8.1 本工作流直接管理的表（7 张）

#### users 表
```sql
CREATE TABLE users (
    user_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(32) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    nickname VARCHAR(64) NOT NULL,
    campus ENUM('GULOU','PUKOU','XIANLIN','SUZHOU') NOT NULL,
    email VARCHAR(128),
    avatar_url VARCHAR(500),
    identity ENUM('REGULAR','HIGH_CREDIT','ADMIN') NOT NULL DEFAULT 'REGULAR',
    status ENUM('NORMAL','BANNED','LOCKED','DEACTIVATED') NOT NULL DEFAULT 'NORMAL',
    registration_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_date DATETIME,
    updated_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_users_status_identity (status, identity)
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### contents 表（单表多态：DEMAND + INFORMATION）
```sql
CREATE TABLE contents (
    content_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    content_type ENUM('DEMAND','INFORMATION') NOT NULL,
    author_id BIGINT UNSIGNED NOT NULL,        -- FK → users
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    tags JSON,
    -- DEMAND 特有字段
    campus ENUM('GULOU','PUKOU','XIANLIN','SUZHOU'),
    location VARCHAR(255),
    reward DECIMAL(10,2),
    deadline DATETIME,
    is_need_agree TINYINT(1) DEFAULT 1,
    demand_status ENUM('OPEN','IN_PROGRESS','COMPLETED','CANCELED','EXPIRED'),
    -- INFORMATION 特有字段
    like_count BIGINT DEFAULT 0,
    comment_count BIGINT DEFAULT 0,
    -- 公共字段
    view_count BIGINT DEFAULT 0,
    favorite_count BIGINT DEFAULT 0,
    status ENUM('DRAFT','PUBLISHED','DELETED') NOT NULL DEFAULT 'DRAFT',
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_date DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_contents_author FOREIGN KEY (author_id) REFERENCES users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    KEY idx_contents_type_status (content_type, status),
    KEY idx_contents_demand_filters (campus, demand_status, deadline)
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### favorites 表
```sql
CREATE TABLE favorites (
    favorite_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,          -- FK → users
    content_id BIGINT UNSIGNED NOT NULL,       -- FK → contents
    content_type ENUM('DEMAND','INFORMATION') NOT NULL,
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_favorites_user_content (user_id, content_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_favorites_content FOREIGN KEY (content_id) REFERENCES contents(content_id)
        ON DELETE CASCADE
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### information_likes 表
```sql
CREATE TABLE information_likes (
    like_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,          -- FK → users
    content_id BIGINT UNSIGNED NOT NULL,       -- FK → contents
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_information_likes_user_content (user_id, content_id),
    CONSTRAINT fk_information_likes_user FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_information_likes_content FOREIGN KEY (content_id) REFERENCES contents(content_id)
        ON DELETE CASCADE
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### comments 表
```sql
CREATE TABLE comments (
    comment_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    target_type ENUM('CONTENT','DISPUTE') NOT NULL,
    target_id BIGINT UNSIGNED NOT NULL,
    author_id BIGINT UNSIGNED NOT NULL,        -- FK → users
    parent_comment_id BIGINT UNSIGNED,          -- FK → comments (自引用)
    text TEXT NOT NULL,
    like_count BIGINT DEFAULT 0,
    status ENUM('ACTIVE','DELETED') NOT NULL DEFAULT 'ACTIVE',
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_date DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_comments_target (target_type, target_id, created_date),
    KEY idx_comments_author (author_id, created_date),
    KEY idx_comments_parent (parent_comment_id),
    CONSTRAINT fk_comments_author FOREIGN KEY (author_id) REFERENCES users(user_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_comments_parent FOREIGN KEY (parent_comment_id) REFERENCES comments(comment_id)
        ON DELETE SET NULL
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### comment_likes 表
```sql
CREATE TABLE comment_likes (
    like_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    comment_id BIGINT UNSIGNED NOT NULL,       -- FK → comments
    user_id BIGINT UNSIGNED NOT NULL,          -- FK → users
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_comment_likes_comment_user (comment_id, user_id),
    CONSTRAINT fk_comment_likes_comment FOREIGN KEY (comment_id) REFERENCES comments(comment_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_comment_likes_user FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### images 表
```sql
CREATE TABLE images (
    image_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    uploader_id BIGINT UNSIGNED NOT NULL,      -- FK → users
    url VARCHAR(500) NOT NULL,
    name VARCHAR(255) NOT NULL,
    size BIGINT UNSIGNED NOT NULL,
    mime_type VARCHAR(64) NOT NULL,
    description VARCHAR(500),
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_images_uploader_created (uploader_id, created_date),
    CONSTRAINT fk_images_uploader FOREIGN KEY (uploader_id) REFERENCES users(user_id)
        ON DELETE RESTRICT
) ENGINE=InnoDB CHARSET=utf8mb4;
```

#### content_images 表（关联表）
```sql
CREATE TABLE content_images (
    relation_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    content_id BIGINT UNSIGNED NOT NULL,       -- FK → contents
    image_id BIGINT UNSIGNED NOT NULL,         -- FK → images
    display_order TINYINT UNSIGNED DEFAULT 0,
    created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_content_images_content_image (content_id, image_id),
    CONSTRAINT fk_content_images_content FOREIGN KEY (content_id) REFERENCES contents(content_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_content_images_image FOREIGN KEY (image_id) REFERENCES images(image_id)
        ON DELETE CASCADE
) ENGINE=InnoDB CHARSET=utf8mb4;
```

### 8.2 外键约束策略总结

| 方向 | 策略 | 说明 |
|---|---|---|
| `user_id` (写作者) → users | `ON DELETE RESTRICT` | 有内容的用户不能直接删，必须先注销 |
| `user_id` (点赞/收藏者) → users | `ON DELETE CASCADE` | 用户注销后清理互动痕迹 |
| `content_id` → contents | `ON DELETE CASCADE` | 内容删除后清理关联数据 |
| `comment_id` (子回复) → comments | `ON DELETE SET NULL` | 父评论删除后，子回复保留 |

---

## 9. 错误码汇总

### 9.1 Token 鉴权 (40100-40103)

| code | HTTP | message | 枚举名 |
|---|---|---|---|
| 40100 | 401 | 认证令牌无效 | `AUTH_TOKEN_INVALID` |
| 40101 | 401 | 认证令牌缺失 | `AUTH_TOKEN_MISSING` |
| 40102 | 401 | 认证令牌过期 | `AUTH_TOKEN_EXPIRED` |
| 40103 | 401 | 认证令牌已被登出失效 | `AUTH_TOKEN_REVOKED` |

### 9.2 用户状态 (40110-40112)

| code | HTTP | message | 枚举名 |
|---|---|---|---|
| 40110 | 400 | 未找到该用户 | `USER_NOT_FOUND` |
| 40111 | 400 | 用户已被锁定 | `USER_LOCKED` |
| 40112 | 400 | 该账户已被封禁 | `USER_BANNED` |

### 9.3 认证业务 (40150-40160)

| code | HTTP | message | 枚举名 |
|---|---|---|---|
| 40150 | 400 | 请输入正确的学号或密码 | `AUTH_LOGIN_FAILED` |
| 40151 | 400 | 输入不能为空 | `AUTH_LOGIN_INPUT_BLANK` |
| 40152 | 400 | 账户已存在 | `AUTH_STUDENT_ID_EXISTS` |
| 40153 | 400 | 密码不匹配 | `AUTH_PASSWORD_MISMATCH` |
| 40154 | 400 | 输入不能为空 | `AUTH_REGISTER_INPUT_BLANK` |
| 40155 | 400 | 学号格式错误 | `VALIDATION_STUDENT_ID_FORMAT` |
| 40156 | 400 | 密码不符合要求 | `VALIDATION_PASSWORD_WEAK` |
| 40159 | 400 | 旧密码错误 | `AUTH_OLD_PASSWORD_INCORRECT` |
| 40160 | 400 | 新输入的两次密码不匹配 | `AUTH_NEW_PASSWORD_MISMATCH` |

### 9.4 内容业务 (40200-40271)

| code | HTTP | message | 枚举名 |
|---|---|---|---|
| 40200 | 400 | 内容不存在 | `CONTENT_NOT_FOUND` |
| 40201 | 400 | 无权进行该操作 | `CONTENT_ACCESS_DENIED` |
| 40202 | 400 | 内容已被删除 | `CONTENT_DELETED` |
| 40250 | 400 | 标题不能为空 | `CONTENT_TITLE_BLANK` |
| 40251 | 400 | 标题长度不能超过100字符 | `CONTENT_TITLE_TOO_LONG` |
| 40252 | 400 | 描述不能为空 | `CONTENT_DESCRIPTION_BLANK` |
| 40253 | 400 | 描述长度不能超过1000字符 | `CONTENT_DESCRIPTION_TOO_LONG` |
| 40260 | 400 | 位置不能为空 | `DEMAND_LOCATION_BLANK` |
| 40261 | 400 | 位置长度不能超过100字符 | `DEMAND_LOCATION_TOO_LONG` |
| 40262 | 400 | 金额不能为负数 | `DEMAND_REWARD_NEGATIVE` |
| 40263 | 400 | 截止时间必须是未来的时间 | `DEMAND_DEADLINE_PAST` |
| 40264 | 400 | 需求正处于进行中 | `DEMAND_ALREADY_ASSIGNED` |
| 40270 | 400 | 评论内容不能为空 | `COMMENT_CONTENT_BLANK` |
| 40271 | 400 | 评论内容长度不能超过500字符 | `COMMENT_CONTENT_TOO_LONG` |

### 9.5 图片业务 (40400-40402)

| code | HTTP | message | 枚举名 |
|---|---|---|---|
| 40400 | 400 | 不支持的文件类型 | `IMAGE_TYPE_INVALID` |
| 40401 | 400 | 文件大小超出限制 | `IMAGE_SIZE_EXCEEDED` |
| 40402 | 400 | 图片解码失败 | `IMAGE_DECODE_FAILED` |

---

## 10. 实施顺序与依赖

### 10.1 开发阶段划分

```
Phase 1: 地基
  ├── Image 域（无依赖，最先实现）
  └── User 域（仅依赖 Image 的 imageId）

Phase 2: 共享社区
  ├── InformationContent 域（依赖 User.findById, Image.findById）
  └── Favorite 功能（依赖 Content）

Phase 3: 公共交互
  └── Comment 域（依赖 User.findById, Content.existsById）
```

### 10.2 详细任务拆解

#### Phase 1a: Image 域

| 序号 | 任务 | 产出 |
|---|---|---|
| 1.1 | 创建 Image 实体 + ImageRepository 接口 | Image.java, ImageRepository.java |
| 1.2 | 实现 ImageDomainService（上传、校验、删除） | ImageDomainService.java |
| 1.3 | 实现 ImageApplicationService | ImageApplicationService.java |
| 1.4 | 实现 ImageController（upload, get, delete） | ImageController.java |
| 1.5 | 实现 Base64 解码 + 文件存储 + 魔数校验 | FileStorageService.java |

#### Phase 1b: User 域

| 序号 | 任务 | 产出 |
|---|---|---|
| 2.1 | 创建 User 实体（含所有状态方法） | User.java |
| 2.2 | 创建 UserRepository 接口 | UserRepository.java |
| 2.3 | 实现 AuthService（注册、登录、登出、密码） | AuthService.java |
| 2.4 | 实现 PasswordEncoder + TokenService | PasswordService.java, TokenService.java |
| 2.5 | 实现 AuthApplicationService | AuthApplicationService.java |
| 2.6 | 实现 AuthController（register, login, logout） | AuthController.java |
| 2.7 | 实现 UserApplicationService（资料、密码、注销） | UserApplicationService.java |
| 2.8 | 实现 UserController（me, profile, password, delete） | UserController.java |
| 2.9 | 实现 Token 鉴权拦截器 | AuthInterceptor.java / SecurityConfig.java |
| 2.10 | 实现管理员用户管理 | UserAdminController.java |

#### Phase 2: InformationContent 域

| 序号 | 任务 | 产出 |
|---|---|---|
| 3.1 | 创建 Content 抽象类 + InformationContent | Content.java, InformationContent.java |
| 3.2 | 创建 ContentRepository 接口 | ContentRepository.java |
| 3.3 | 实现 ContentDomainService | ContentDomainService.java |
| 3.4 | 实现 ContentApplicationService | ContentApplicationService.java |
| 3.5 | 实现 ContentController（发布、列表、详情、删除） | ContentController.java |
| 3.6 | 创建 Favorite 实体 + FavoriteRepository | Favorite.java, FavoriteRepository.java |
| 3.7 | 实现收藏/取消收藏 + 收藏列表 | 扩展 ContentApplicationService |
| 3.8 | 创建 InformationLike + Repository | InformationLike.java |
| 3.9 | 实现资讯点赞/取消点赞 | 扩展 ContentApplicationService |

#### Phase 3: Comment 域

| 序号 | 任务 | 产出 |
|---|---|---|
| 4.1 | 创建 Comment 实体 | Comment.java |
| 4.2 | 创建 CommentRepository 接口 | CommentRepository.java |
| 4.3 | 实现递归导航算法（两种查询模式） | CommentDomainService.java |
| 4.4 | 实现 CommentApplicationService | CommentApplicationService.java |
| 4.5 | 实现 CommentController | CommentController.java |
| 4.6 | 创建 CommentLike + Repository | CommentLike.java |
| 4.7 | 实现评论点赞/取消点赞 | 扩展 CommentDomainService |
| 4.8 | 预留 CommentTargetType.DISPUTE 契约 | CommentTargetType 枚举 |

### 10.3 单元测试重点

| 域 | 测试重点 |
|---|---|
| Image | Base64 解码正确性、文件类型校验、大小限制、物理删除 |
| User | 注册学号唯一性、密码加密、登录状态校验、状态转换边界 |
| InformationContent | 单表多态 CRUD、点赞防重、收藏防重 |
| Comment | 无限级递归查询、parent_comment_id 正确性、删除 SET NULL |

---

> **附录**：详细 API 规范见 `docs/P3/API规范文档.md`，数据库完整 DDL 见 `docs/P3/Create_table.sql`，类图设计见 `docs/P3/类图设计.md`。
