# API规范文档

---

## 一、用户

### 业务说明

用户模块负责账号全生命周期管理。注册时绑定学号与校区；登录后下发 JWT Token 用于后续接口鉴权。普通用户可查看/修改个人资料、管理收藏与关注列表，并维护个人头像；管理员可查询用户列表并对违规账号执行启用/禁用操作。

### Interface: AuthController

#### 用户注册

- API:
```http request
POST /api/auth/register
```

- Request Body:
```json
{
  "studentId": "string (必填) - 学号",
  "password": "string (必填) - 密码",
  "confirmPassword": "string (必填) - 确认密码",
  "nickname": "string (必填) - 昵称",
  "campus": "string (必填) - 校区"
}
```

- RegisterRequest DTO:
```java
class RegisterRequest {
    String studentId;
    String password;
    String confirmPassword;
    String nickname;
    String campus;
}
```

- Response:
```json
{
  "code": 2000, 
  "message": "注册成功",
  "data": {
    "userId": "string - 用户ID",
    "studentId": "string - 学号",
    "nickname": "string - 昵称",
    "campus": "string - 校区"
  }
}
```

- RegisterResponse DTO:
```java
class RegisterResponse {
    String userId;
    String studentId;
    String nickname;
    String campus;
        List<Long> imageIds;

    "studentId": "string - 学号",
    "nickname": "string - 昵称",
    "campus": "string - 校区",
    "email": "string - 电子邮箱",
    "avatarUrl": "string - 头像URL"
  }
}
```

- UserProfileResponse DTO:
```java
class UserProfileResponse {
    String userId;
    String studentId;
    String nickname;
    String campus;
    String email;
  String avatarUrl;
}
```

#### 用户个人资料更新

- API:
```http request
PUT /api/users/{userId}/profile
```

- Path Parameter:
```json
{
  "userId": "string (必填) - 用户ID"
}
```

- Request Body:
```json
{
  "nickname": "string (可选) - 昵称",
  "campus": "string (可选) - 校区",
  "email": "string (可选) - 电子邮箱"
}
```

- UpdateUserProfileRequest DTO:
```java
class UpdateUserProfileRequest {
    String nickname;
    String campus;
    String email;
}
```

- Response:
```json
{
  "code": 2000, 
  "message": "更新成功",
  "data": {
    "userId": "string - 用户ID",
    "studentId": "string - 学号",
    "nickname": "string - 昵称",
    "campus": "string - 校区",
    "email": "string - 电子邮箱",
    "avatarUrl": "string - 头像URL"
  }
}
```

- UpdateUserProfileResponse DTO:
```java
class UpdateUserProfileResponse {
    String userId;
    String studentId;
    String nickname;
    String campus;
    String email;
    String avatarUrl;
}
```

#### 更新用户头像

- API:
```http request
PUT /api/users/{userId}/avatar
```

- Path Parameter:
```json
{
  "userId": "string (必填) - 用户ID"
}
```

- Request Body:
```json
{
  "imageId": "long (必填) - 新头像图片ID（来自图片上传接口）"
}
```

- UpdateUserAvatarRequest DTO:
```java
class UpdateUserAvatarRequest {
    Long imageId;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "头像更新成功",
  "data": {
    "userId": "string - 用户ID",
    "avatarUrl": "string - 最新头像URL"
  }
}
```

- UpdateUserAvatarResponse DTO:
```java
class UpdateUserAvatarResponse {
    String userId;
    String avatarUrl;
}
```

#### 账户注销

- API:
```http request
DELETE /api/users/{userId}
```
- Path Parameter:
```json
{
  "userId": "string (必填) - 用户ID"
}
```

- Response:
```json
{
  "code": 2000, 
  "message": "账户已注销",
  "data": null
}
```

#### 用户密码修改

- API:
```http request
PUT /api/users/{userId}/password
```

- Path Parameter:
```json
{
  "userId": "string (必填) - 用户ID"
}
```

- Request Body:
```json
{
  "currentPassword": "string (必填) - 当前密码",
  "newPassword": "string (必填) - 新密码",
  "confirmNewPassword": "string (必填) - 确认新密码"
}
```

- UpdateUserPasswordRequest DTO:
```java
class UpdateUserPasswordRequest {
    String currentPassword;
    String newPassword;
    String confirmNewPassword;
}
```

- Response:
```json
{
  "code": 2000, 
  "message": "密码修改成功",
  "data": null
}
```

### Interface: UserAdminController

#### 获取用户列表

- API:
```http request
GET /api/admin/users
```

- 权限: 管理员

- Query Parameters:
```json
{
  "keyword": "string (可选) - 按学号或昵称模糊搜索",
  "status": "string (可选) - 过滤用户状态：ACTIVE / BANNED / DELETED",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认20"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取用户列表成功",
  "data": {
    "items": [
      {
        "userId": "long - 用户ID",
        "studentId": "string - 学号",
        "nickname": "string - 昵称",
        "email": "string - 邮箱",
        "creditScore": "number - 信用分",
        "status": "string - 账户状态（ACTIVE/BANNED/DELETED）",
        "createdDate": "datetime - 注册时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- AdminUserListQuery DTO:
```java
class AdminUserListQuery {
    String keyword;
    UserStatus status;
    int page = 1;
    int pageSize = 20;
}
```

- AdminUserListItemResponse DTO:
```java
class AdminUserListItemResponse {
    Long userId;
    String studentId;
    String nickname;
    String email;
    BigDecimal creditScore;
    UserStatus status;       // ACTIVE / BANNED / DELETED
    LocalDateTime createdDate;
}
```

- AdminUserPageResponse DTO:
```java
class AdminUserPageResponse {
    List<AdminUserListItemResponse> items;
    Long total;
    int page;
    int pageSize;
}
```

#### 更改用户状态

- API:
```http request
PATCH /api/admin/users/{userId}/status
```

- 权限: 管理员

- Path Variable: `userId` - 目标用户ID

- Request Body:
```json
{
  "status": "string (必填) - 目标状态：ACTIVE（恢复正常）或 BANNED（封禁）",
  "reason": "string (必填) - 操作原因"
}
```

- UpdateUserStatusRequest DTO:
```java
class UpdateUserStatusRequest {
    UserStatus status;  // ACTIVE / BANNED
    String reason;      // 必填
}
```

- Response:
```json
{
  "code": 2000,
  "message": "用户状态已更新",
  "data": {
    "userId": "long - 用户ID",
    "nickname": "string - 昵称",
    "status": "string - 更新后状态",
    "updatedDate": "datetime - 操作时间"
  }
}
```

- UpdateUserStatusResponse DTO:
```java
class UpdateUserStatusResponse {
    Long userId;
    String nickname;
    UserStatus status;
    LocalDateTime updatedDate;
}
```

### Application: UserAdminApplicationService

```java
interface UserAdminApplicationService {
    AdminUserPageResponse listUsers(AdminUserListQuery query);
    UpdateUserStatusResponse updateUserStatus(Long userId, UpdateUserStatusRequest request, Long adminId);
}
```

### Application: AuthApplicationService

```java 
interface AuthApplicationService {
    RegisterResponse register(RegisterRequest request);
    LoginResponse login(LoginRequest request);
    void logout(Long userId);
}
```

### Application: UserApplicationService

```java
interface UserApplicationService {
    UpdateUserProfileResponse updateUserProfile(Long userId, UpdateUserProfileRequest request);
    UserProfileResponse getUserProfile(Long userId);
    UserProfileResponse getCurrentUserProfile();
    UpdateUserAvatarResponse updateUserAvatar(Long userId, UpdateUserAvatarRequest request);
    void updateUserPassword(Long userId, UpdateUserPasswordRequest request);
    void deleteUserAccount(Long userId);
}
```

### Domain: UserRepository

```java
interface UserRepository {
    User findByStudentId(String studentId);
    User findById(Long userId);
    void save(User user);
    boolean existsByStudentId(String studentId);
}
```

---

## 二、内容

### 业务说明

内容模块支持两类发布物：**需求（DemandContent）**——用户发布求助/交易需求，进入撮合流程；**资讯（InformationContent）**——用户分享经验或公告，仅供浏览。两类内容均支持评论；用户可收藏内容；管理员可审核并下架违规内容。

### Interface: ContentController

#### 发布需求

- API:

```http request
POST /api/contents/demands
```

- Request Body:

```json
{
  "title": "string (必填) - 需求标题",
  "description": "string (必填) - 需求描述",
  "tags": ["string"] - 需求标签数组（如：代取快递、代排队等）",
  "location": "string (必填) - 需求位置",
  "reward": "number (必填) - 需求报酬",
  "deadline": "datetime (必填) - 需求截止时间",
  "isNeedAgree": "string (必填) - 接单是否需要需求方同意",
  "campus": "string (可选) - 校区，默认为发布者所在校区",
  "imageIds": ["long"] - 附图ID列表（可选，来自图片上传接口）
}
```

- CreateDemandRequest DTO:
```java
class CreateDemandRequest {
    String title;
    String description;
    List<String> tags;
    String location;
    BigDecimal reward;
    LocalDateTime deadline;
    Boolean isNeedAgree;
    String campus; // 可选，默认为发布者所在校区
  List<Long> imageIds;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "发布需求成功",
  "data": {
    "contentId": "long - 内容ID",
    "title": "string - 需求标题",
    "authorId": "long - 发布者ID",
    "status": "string - 发布状态（DRAFT, PUBLISHED, DELETED）",
    "createdDate": "datetime - 创建时间",
    "isNeedAgree": "boolean - 接单是否需要需求方同意",
    "campus": "string - 校区",
    "images": [
      {
        "imageId": "long - 图片ID",
        "url": "string - 图片访问URL"
      }
    ]
  }
}
```

- CreateDemandResponse DTO:
```java
class CreateDemandResponse {
    Long contentId;
    String title;
    Long authorId;
    String status;
    LocalDateTime createdDate;
  List<ImageItemResponse> images;
}
```

#### 发布信息

- API:
```http request
POST /api/contents/information
```

- Request Body:
```json
{
  "title": "string (必填) - 信息标题",
  "description": "string (必填) - 信息描述",
  "tags": ["string"] - 信息标签数组（如：失物招领、学习咨询等）",
  "imageIds": ["long"] - 附图ID列表（可选，来自图片上传接口）
}
```

- CreateInformationRequest DTO:
```java
class CreateInformationRequest {
    String title;
    String description;
    List<String> tags;
  List<Long> imageIds;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "发布信息成功",
  "data": {
    "contentId": "long - 内容ID",
    "title": "string - 信息标题",
    "authorId": "long - 发布者ID",
    "status": "string - 发布状态",
    "createdDate": "datetime - 创建时间",
    "images": [
      {
        "imageId": "long - 图片ID",
        "url": "string - 图片访问URL"
      }
    ]
  }
}
```

- CreateInformationResponse DTO:
```java
class CreateInformationResponse {
    Long contentId;
    String title;
    Long authorId;
    String status;
    LocalDateTime createdDate;
  List<ImageItemResponse> images;
}
```

#### 获取需求列表

- API:
```http request
GET /api/contents/demands?campus={campus}&tag={tag}&sortBy={sortBy}&page={page}&pageSize={pageSize}
```

- Query Parameters:
```json
{
  "campus": "string (可选) - 校区筛选",
  "tag": "string (可选) - 标签筛选",
  "sortBy": "string (可选) - 排序方式（createdDate, reward, deadline）",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取需求列表成功",
  "data": {
    "items": [
      {
        "contentId": "long - 内容ID",
        "title": "string - 标题",
        "description": "string - 描述",
        "authorId": "long - 发布者ID",
        "tags": ["string"] - 标签数组",
        "location": "string - 位置",
        "reward": "number - 报酬",
        "deadline": "datetime - 截止时间",
        "campus": "string - 校区",
        "viewCount": "long - 浏览数",
        "favoriteCount": "long - 收藏数",
        "status": "string - 需求状态（OPEN, IN_PROGRESS, COMPLETED, CANCELED, EXPIRED）",
        "context_status": "string - 内容状态(DRAFT, PUBLISHED, DELETED)"
        "createdDate": "datetime - 创建时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- DemandListQuery DTO:
```java
class DemandListQuery {
    String campus;
    String tag;
    String sortBy;    // createdDate, reward, deadline
    int page = 1;
    int pageSize = 10;
}
```

- DemandListItemResponse DTO:
```java
class DemandListItemResponse {
    Long contentId;
    String title;
    String description;
    Long authorId;
    List<String> tags;
    String location;
    BigDecimal reward;
    LocalDateTime deadline;
    String campus;
    Long viewCount;
    Long favoriteCount;
    List<ImageItemResponse> images;
    String demandStatus;   // OPEN, IN_PROGRESS, COMPLETED, CANCELED, EXPIRED
    String contentStatus;  // DRAFT, PUBLISHED, DELETED
    LocalDateTime createdDate;
}
```

#### 获取信息列表

- API:
```http request
GET /api/contents/information?tag={tag}&sortBy={sortBy}&page={page}&pageSize={pageSize}
```

- Query Parameters:
```json
{
  "tag": "string (可选) - 标签筛选",
  "sortBy": "string (可选) - 排序方式（createdDate, viewCount, likeCount）",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取信息列表成功",
  "data": {
    "items": [
      {
        "contentId": "long - 内容ID",
        "title": "string - 标题",
        "description": "string - 描述",
        "authorId": "long - 发布者ID",
        "tags": ["string"] - 标签数组",
        "viewCount": "long - 浏览数",
        "favoriteCount": "long - 收藏数",
        "likeCount": "long - 点赞数",
        "commentCount": "long - 评论数",
        "status": "string - 信息状态（DRAFT, PUBLISHED, DELETED）",
        "createdDate": "datetime - 创建时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- InformationListQuery DTO:
```java
class InformationListQuery {
    String tag;
    String sortBy;    // createdDate, viewCount, likeCount
    int page = 1;
    int pageSize = 10;
}
```

- InformationListItemResponse DTO:
```java
class InformationListItemResponse {
    Long contentId;
    String title;
    String description;
    Long authorId;
    List<String> tags;
    Long viewCount;
    Long favoriteCount;
    Long likeCount;
    Long commentCount;
    List<ImageItemResponse> images;
    String status;    // DRAFT, PUBLISHED, DELETED
    LocalDateTime createdDate;
}
```

#### 获取需求详情

- API:
```http request
GET /api/contents/demands/{contentId}
```

- Path Parameter:
```json
{
  "contentId": "long (必填) - 内容ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取需求详情成功",
  "data": {
    "contentId": "long - 内容ID",
    "title": "string - 标题",
    "description": "string - 描述",
    "authorId": "long - 发布者ID",
    "authorName": "string - 发布者昵称",
    "authorCampus": "string - 发布者校区",
    "tags": ["string"] - 标签数组",
    "location": "string - 位置",
    "reward": "number - 报酬",
    "deadline": "datetime - 截止时间",
    "campus": "string - 校区",
    "viewCount": "long - 浏览数",
    "favoriteCount": "long - 收藏数",
    "images": [
      {
        "imageId": "long - 图片ID",
        "url": "string - 图片访问URL"
      }
    ],
    "status": "string - 需求状态",
    "createdDate": "datetime - 创建时间",
    "updatedDate": "datetime - 更新时间"
  }
}
```

- DemandDetailResponse DTO:
```java
class DemandDetailResponse {
    Long contentId;
    String title;
    String description;
    Long authorId;
    String authorName;
    String authorCampus;
    List<String> tags;
    String location;
    BigDecimal reward;
    LocalDateTime deadline;
    String campus;
    Long viewCount;
    Long favoriteCount;
    List<ImageItemResponse> images;
    String demandStatus;   // OPEN, IN_PROGRESS, COMPLETED, CANCELED, EXPIRED
    String contentStatus;  // DRAFT, PUBLISHED, DELETED
    LocalDateTime createdDate;
    LocalDateTime updatedDate;
}
```

#### 获取信息详情

- API:
```http request
GET /api/contents/information/{contentId}
```

- Path Parameter:
```json
{
  "contentId": "long (必填) - 内容ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取信息详情成功",
  "data": {
    "contentId": "long - 内容ID",
    "title": "string - 标题",
    "description": "string - 描述",
    "authorId": "long - 发布者ID",
    "authorName": "string - 发布者昵称",
    "tags": ["string"] - 标签数组",
    "viewCount": "long - 浏览数",
    "favoriteCount": "long - 收藏数",
    "likeCount": "long - 点赞数",
    "commentCount": "long - 评论数",
    "images": [
      {
        "imageId": "long - 图片ID",
        "url": "string - 图片访问URL"
      }
    ],
    "status": "string - 信息状态",
    "createdDate": "datetime - 创建时间",
    "updatedDate": "datetime - 更新时间"
  }
}
```

- InformationDetailResponse DTO:
```java
class InformationDetailResponse {
    Long contentId;
    String title;
    String description;
    Long authorId;
    String authorName;
    List<String> tags;
    Long viewCount;
    Long favoriteCount;
    Long likeCount;
    Long commentCount;
    List<ImageItemResponse> images;
    String status;    // DRAFT, PUBLISHED, DELETED
    LocalDateTime createdDate;
    LocalDateTime updatedDate;
}
```

#### 收藏内容

- API:
```http request
POST /api/contents/{contentId}/favorites
```

- Path Parameter:
```json
{
  "contentId": "long (必填) - 内容ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "收藏成功",
  "data": {
    "favoriteId": "long - 收藏ID",
    "contentId": "long - 内容ID",
    "contentType": "string - 内容类型（DEMAND, INFORMATION）",
    "createdDate": "datetime - 收藏时间"
  }
}
```

- FavoriteResponse DTO:
```java
class FavoriteResponse {
    Long favoriteId;
    Long contentId;
    String contentType;    // DEMAND, INFORMATION
    LocalDateTime createdDate;
}
```

#### 取消收藏

- API:
```http request
DELETE /api/contents/{contentId}/favorites
```

- Response:
```json
{
  "code": 2000,
  "message": "取消收藏成功",
  "data": null
}
```

#### 获取收藏列表

- API:
```http request
GET /api/users/favorites?contentType={contentType}&sortBy={sortBy}&page={page}&pageSize={pageSize}
```

- Query Parameters:
```json
{
  "contentType": "string (可选) - 内容类型筛选（DEMAND, INFORMATION, 不指定则返回全部）",
  "sortBy": "string (可选) - 排序方式（createdDate, reward, viewCount, deadline）",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取收藏列表成功",
  "data": {
    "items": [
      {
        "favoriteId": "long - 收藏ID",
        "contentId": "long - 内容ID",
        "contentType": "string - 内容类型（DEMAND, INFORMATION）",
        "title": "string - 内容标题",
        "description": "string - 内容描述（截取前100字）",
        "authorId": "long - 内容发布者ID",
        "authorName": "string - 内容发布者昵称",
        "viewCount": "long - 浏览数",
        "favoriteCount": "long - 收藏数",
        "status": "string - 内容状态",
        "tags": ["string"] - 标签数组",
        "reward": "number (仅DEMAND) - 需求报酬",
        "deadline": "datetime (仅DEMAND) - 需求截止时间",
        "campus": "string (仅DEMAND) - 校区",
        "location": "string (仅DEMAND) - 位置",
        "likeCount": "long (仅INFORMATION) - 点赞数",
        "commentCount": "long (仅INFORMATION) - 评论数",
        "contentCreatedDate": "datetime - 内容创建时间",
        "favoriteCreatedDate": "datetime - 收藏时间"
      }
    ],
    "total": "long - 总收藏数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- FavoriteListItemResponse DTO:
```java
class FavoriteListItemResponse {
    Long favoriteId;
    Long contentId;
    String contentType;
    String title;
    String description;
    Long authorId;
    String authorName;
    Long viewCount;
    Long favoriteCount;
    String status;
    List<String> tags;
    // DEMAND specific fields
    BigDecimal reward;
    LocalDateTime deadline;
    String campus;
    String location;
    // INFORMATION specific fields
    Long likeCount;
    Long commentCount;
    // Timestamps
    LocalDateTime contentCreatedDate;
    LocalDateTime favoriteCreatedDate;
}
```

#### 点赞信息

- API:
```http request
POST /api/contents/information/{contentId}/like
```

- Path Parameter:
```json
{
  "contentId": "long (必填) - 内容ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "点赞成功",
  "data": {
    "contentId": "long - 内容ID",
    "likeCount": "long - 当前点赞数"
  }
}
```

- LikeResponse DTO:
```java
class LikeResponse {
    Long contentId;
    Long likeCount;
}
```

#### 取消点赞

- API:
```http request
DELETE /api/contents/information/{contentId}/like
```

- Response:
```json
{
  "code": 2000,
  "message": "取消点赞成功",
  "data": {
    "contentId": "long - 内容ID",
    "likeCount": "long - 当前点赞数"
  }
}
```

### Interface: CommentController

#### 发表评论

- API:
```http request
POST /api/comments
```

- Request Body:
```json
{
  "targetId": "long (必填) - 目标ID（内容ID或纠纷ID）",
  "targetType": "string (必填) - 目标类型（CONTENT, DISPUTE）",
  "parentCommentId": "long (可选) - 父评论ID（多级评论）",
  "text": "string (必填) - 评论内容"
}
```

- CreateCommentRequest DTO:
```java
class CreateCommentRequest {
    Long targetId;
    String targetType;
    Long parentCommentId;
    String text;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "评论成功",
  "data": {
    "commentId": "long - 评论ID",
    "targetId": "long - 目标ID",
    "targetType": "string - 目标类型",
    "authorId": "long - 评论者ID",
    "authorName": "string - 评论者昵称",
    "text": "string - 评论内容",
    "likeCount": "long - 点赞数",
    "createdDate": "datetime - 创建时间"
  }
}
```

- CreateCommentResponse DTO:
```java
class CreateCommentResponse {
    Long commentId;
    Long targetId;
    String targetType;
    Long authorId;
    String authorName;
    String text;
    Long likeCount;
    LocalDateTime createdDate;
}
```

#### 获取评论列表

- API:
```http request
GET /api/comments?targetId={targetId}&targetType={targetType}&page={page}&pageSize={pageSize}
```

- Query Parameters:
```json
{
  "targetId": "long (必填) - 目标ID",
  "targetType": "string (必填) - 目标类型（CONTENT, DISPUTE）",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取评论列表成功",
  "data": {
    "items": [
      {
        "commentId": "long - 评论ID",
        "targetId": "long - 目标ID",
        "targetType": "string - 目标类型",
        "authorId": "long - 评论者ID",
        "authorName": "string - 评论者昵称",
        "text": "string - 评论内容",
        "likeCount": "long - 点赞数",
        "replyCount": "long - 回复数",
        "status": "string - 评论状态（ACTIVE, DELETED）",
        "createdDate": "datetime - 创建时间",
        "replies": [
          {
            "commentId": "long - 回复评论ID",
            "parentCommentId": "long - 父评论ID",
            "authorId": "long - 回复者ID",
            "authorName": "string - 回复者昵称",
            "text": "string - 回复内容",
            "likeCount": "long - 点赞数",
            "createdDate": "datetime - 创建时间"
          }
        ]
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- CommentReplyResponse DTO:
```java
class CommentReplyResponse {
    Long commentId;
    Long parentCommentId;
    Long authorId;
    String authorName;
    String text;
    Long likeCount;
    LocalDateTime createdDate;
}
```

- CommentListItemResponse DTO:
```java
class CommentListItemResponse {
    Long commentId;
    Long targetId;
    String targetType;
    Long authorId;
    String authorName;
    String text;
    Long likeCount;
    Long replyCount;
    String status;    // ACTIVE, DELETED
    LocalDateTime createdDate;
    List<CommentReplyResponse> replies;
}
```

#### 点赞评论

- API:
```http request
POST /api/comments/{commentId}/like
```

- Path Parameter:
```json
{
  "commentId": "long (必填) - 评论ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "点赞成功",
  "data": {
    "commentId": "long - 评论ID",
    "likeCount": "long - 当前点赞数"
  }
}
```

- CommentLikeResponse DTO:
```java
class CommentLikeResponse {
    Long commentId;
    Long likeCount;
}
```

#### 删除评论

- API:
```http request
DELETE /api/comments/{commentId}
```

- Path Parameter:
```json
{
  "commentId": "long (必填) - 评论ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "删除成功",
  "data": null
}
```

### Application: ContentApplicationService

```java
interface ContentApplicationService {
    CreateDemandResponse publishDemand(CreateDemandRequest request);
    CreateInformationResponse publishInformation(CreateInformationRequest request);
    DemandDetailResponse getDemandDetail(Long contentId);
    InformationDetailResponse getInformationDetail(Long contentId);
    List<DemandListItemResponse> listDemands(DemandListQuery query);
    List<InformationListItemResponse> listInformation(InformationListQuery query);
    FavoriteResponse addFavorite(Long userId, Long contentId, String contentType);
    void removeFavorite(Long userId, Long contentId);
    List<FavoriteListItemResponse> listFavorites(Long userId, FavoriteListQuery query);
}
```

### Application: CommentApplicationService

```java
interface CommentApplicationService {
    CreateCommentResponse createComment(CreateCommentRequest request);
    List<CommentListItemResponse> listComments(Long targetId, String targetType, int page, int pageSize);
    void deleteComment(Long commentId);
    void likeComment(Long commentId);
}
```

### Domain: ContentRepository

```java
interface ContentRepository {
    Optional<DemandContent> findDemandById(Long contentId);
    Optional<InformationContent> findInformationById(Long contentId);
    List<DemandContent> findDemands(DemandListQuery query);
    List<InformationContent> findInformation(InformationListQuery query);
    long countDemands(DemandListQuery query);
    long countInformation(InformationListQuery query);
    void saveDemand(DemandContent demand);
    void saveInformation(InformationContent information);
    void deleteById(Long contentId);
    boolean existsById(Long contentId);
}
```

### Domain: FavoriteRepository

```java
interface FavoriteRepository {
    Optional<Favorite> findByUserIdAndContentId(Long userId, Long contentId);
    List<Favorite> findByUserId(Long userId, FavoriteListQuery query);
    long countByUserId(Long userId, String contentType);
    void save(Favorite favorite);
    void deleteByUserIdAndContentId(Long userId, Long contentId);
    boolean existsByUserIdAndContentId(Long userId, Long contentId);
}
```

### Domain: CommentRepository

```java
interface CommentRepository {
    Optional<Comment> findById(Long commentId);
    List<Comment> findTopLevelByTarget(Long targetId, String targetType, int page, int pageSize);
    List<Comment> findRepliesByParentId(Long parentCommentId);
    long countTopLevelByTarget(Long targetId, String targetType);
    void save(Comment comment);
    void deleteById(Long commentId);
    boolean existsById(Long commentId);
}
```

---

## 三、订单

### 业务说明

订单模块承载需求的履约过程。需求发布后，协助方发起接单请求（OrderRequest）；需求方审核并确认后，生成正式订单（Order）；双方均可在约定条件下取消；订单完成后系统自动触发评价提醒，并向双方推送系统消息，同时通过领域事件触发信用加分。

### Interface: OrderRequestController

#### 发起接单请求（协助方）

- API:
```http request
POST /api/order-requests
```

- Request Body:
```json
{
  "demandId": "long (必填) - 需求ID",
  "applyMessage": "string (可选) - 接单说明"
}
```

- CreateOrderRequestRequest DTO:
```java
class CreateOrderRequestRequest {
    Long demandId;
    String applyMessage;
}
```

- Response（需求配置无需审核，直接建单）:
```json
{
  "code": 2000,
  "message": "接单成功，订单已创建",
  "data": {
    "action": "ORDER_CREATED",
    "order": {
      "orderId": "long - 订单ID",
      "demandId": "long - 需求ID",
      "clientId": "long - 需求方ID",
      "providerId": "long - 协助方ID",
      "reward": "number - 订单报酬",
      "status": "string - 订单状态（CREATED）",
      "createdDate": "datetime - 创建时间"
    },
    "request": null
  }
}
```

- Response（需求配置需要审核，先创建请求）:
```json
{
  "code": 2000,
  "message": "接单请求已提交，等待需求方处理",
  "data": {
    "action": "REQUEST_CREATED",
    "order": null,
    "request": {
      "requestId": "long - 接单请求ID",
      "demandId": "long - 需求ID",
      "clientId": "long - 需求方ID",
      "providerId": "long - 协助方ID",
      "providerName": "string - 协助方昵称",
      "providerCampus": "string - 协助方校区",
      "providerCreditLevel": "string - 协助方信用等级",
      "providerCreditScore": "number - 协助方信用分",
      "applyMessage": "string - 接单说明",
      "status": "string - 请求状态（PENDING）",
      "createdDate": "datetime - 创建时间"
    }
  }
}
```

- SubmitOrderIntentResponse DTO:
```java
class SubmitOrderIntentResponse {
    String action; // ORDER_CREATED or REQUEST_CREATED
    OrderSummaryResponse order;
    OrderRequestSummaryResponse request;
}
```

- OrderSummaryResponse DTO:
```java
class OrderSummaryResponse {
    Long orderId;
    Long demandId;
    Long clientId;
    Long providerId;
    BigDecimal reward;
    String status;
    LocalDateTime createdDate;
}
```

- OrderRequestSummaryResponse DTO:
```java
class OrderRequestSummaryResponse {
    Long requestId;
    Long demandId;
    Long clientId;
    Long providerId;
    String providerName;
    String providerCampus;
    String providerCreditLevel;
    BigDecimal providerCreditScore;
    String applyMessage;
    String status; // PENDING, APPROVED, REJECTED, CANCELED
    LocalDateTime createdDate;
}
```

#### 查看某需求的接单请求列表（需求方）

- API:
```http request
GET /api/demands/{demandId}/order-requests?page={page}&pageSize={pageSize}
```

- Path Parameter:
```json
{
  "demandId": "long (必填) - 需求ID"
}
```

- Query Parameters:
```json
{
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取接单请求列表成功",
  "data": {
    "items": [
      {
        "requestId": "long - 请求ID",
        "providerId": "long - 协助方ID",
        "providerName": "string - 协助方昵称",
        "providerCampus": "string - 协助方校区",
        "providerCreditLevel": "string - 协助方信用等级",
        "providerCreditScore": "number - 协助方信用分",
        "applyMessage": "string - 接单说明",
        "status": "string - 请求状态",
        "createdDate": "datetime - 创建时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

#### 同意接单请求并创建订单（需求方）

- API:
```http request
POST /api/order-requests/{requestId}/approve
```

- Path Parameter:
```json
{
  "requestId": "long (必填) - 请求ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "已同意接单请求，订单创建成功",
  "data": {
    "requestId": "long - 请求ID",
    "requestStatus": "string - 请求状态（APPROVED）",
    "order": {
      "orderId": "long - 订单ID",
      "demandId": "long - 需求ID",
      "clientId": "long - 需求方ID",
      "providerId": "long - 协助方ID",
      "reward": "number - 订单报酬",
      "status": "string - 订单状态（CREATED）",
      "createdDate": "datetime - 创建时间"
    }
  }
}
```

```json
{
  "code": 4000,
  "message": "处理失败 - 请求不存在",
  "data": null
}
```

- ApproveOrderRequestResponse DTO:
```java
class ApproveOrderRequestResponse {
    Long requestId;
    String requestStatus;
    OrderSummaryResponse order;
}
```

#### 拒绝接单请求（需求方）

- API:
```http request
POST /api/order-requests/{requestId}/reject
```

- Path Parameter:
```json
{
  "requestId": "long (必填) - 请求ID"
}
```

- Request Body:
```json
{
  "reason": "string (可选) - 拒绝原因"
}
```

- RejectOrderRequest DTO:
```java
class RejectOrderRequest {
    String reason;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "已拒绝接单请求",
  "data": {
    "requestId": "long - 请求ID",
    "requestStatus": "string - 请求状态（REJECTED）"
  }
}
```

#### 撤回接单请求（协助方）

- API:
```http request
POST /api/order-requests/{requestId}/cancel
```

- Path Parameter:
```json
{
  "requestId": "long (必填) - 请求ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "已撤回接单请求",
  "data": {
    "requestId": "long - 请求ID",
    "requestStatus": "string - 请求状态（CANCELED）"
  }
}
```

### Interface: OrderController

#### 获取订单详情

- API:
```http request
GET /api/orders/{orderId}
```

- Path Parameter:
```json
{
  "orderId": "long (必填) - 订单ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取订单详情成功",
  "data": {
    "orderId": "long - 订单ID",
    "demandId": "long - 需求ID",
    "demandTitle": "string - 需求标题",
    "requiresApproval": "boolean - 是否需要需求方同意",
    "clientId": "long - 需求方ID",
    "clientName": "string - 需求方昵称",
    "providerId": "long - 协助方ID",
    "providerName": "string - 协助方昵称",
    "reward": "number - 订单报酬",
    "status": "string - 订单状态",
    "createdDate": "datetime - 创建时间",
    "acceptedDate": "datetime - 同意/自动接单时间",
    "completedDate": "datetime - 完成时间",
    "canceledDate": "datetime - 取消时间"
  }
}
```

- OrderDetailResponse DTO:
```java
class OrderDetailResponse {
    Long orderId;
    Long demandId;
    String demandTitle;
    Boolean requiresApproval;
    Long clientId;
    String clientName;
    Long providerId;
    String providerName;
    BigDecimal reward;
    String status;    // CREATED, IN_PROGRESS, COMPLETED, CANCELED
    LocalDateTime createdDate;
    LocalDateTime acceptedDate;
    LocalDateTime completedDate;
    LocalDateTime canceledDate;
}
```

#### 完成订单

- API:
```http request
PUT /api/orders/{orderId}/complete
```

- Path Parameter:
```json
{
  "orderId": "long (必填) - 订单ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "订单已完成",
  "data": {
    "orderId": "long - 订单ID",
    "status": "string - 订单状态（COMPLETED）",
    "completedDate": "datetime - 完成时间"
  }
}
```

- OrderStatusResponse DTO:
```java
class OrderStatusResponse {
    Long orderId;
    String status;
    LocalDateTime completedDate;
}
```

#### 取消订单

- API:
```http request
PUT /api/orders/{orderId}/cancel
```

- Path Parameter:
```json
{
  "orderId": "long (必填) - 订单ID"
}
```

- Request Body:
```json
{
  "reason": "string (必填) - 取消原因"
}
```

- CancelOrderRequest DTO:
```java
class CancelOrderRequest {
    String reason;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "订单已取消",
  "data": {
    "orderId": "long - 订单ID",
    "status": "string - 订单状态（CANCELED）",
    "canceledDate": "datetime - 取消时间"
  }
}
```

- CancelOrderResponse DTO:
```java
class CancelOrderResponse {
    Long orderId;
    String status;
    LocalDateTime canceledDate;
}
```

#### 获取我的订单列表

- API:
```http request
GET /api/orders/me?role={role}&status={status}&page={page}&pageSize={pageSize}
```

- Query Parameters:
```json
{
  "role": "string (可选) - 角色筛选（CLIENT, PROVIDER，不指定则返回全部）",
  "status": "string (可选) - 状态筛选（CREATED, IN_PROGRESS, COMPLETED, CANCELED）",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取订单列表成功",
  "data": {
    "items": [
      {
        "orderId": "long - 订单ID",
        "demandId": "long - 需求ID",
        "demandTitle": "string - 需求标题",
        "clientId": "long - 需求方ID",
        "clientName": "string - 需求方昵称",
        "providerId": "long - 协助方ID",
        "providerName": "string - 协助方昵称",
        "reward": "number - 订单报酬",
        "status": "string - 订单状态",
        "createdDate": "datetime - 创建时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- OrderListQuery DTO:
```java
class OrderListQuery {
    String role;      // CLIENT, PROVIDER
    String status;    // CREATED, IN_PROGRESS, COMPLETED, CANCELED
    int page = 1;
    int pageSize = 10;
}
```

- OrderListItemResponse DTO:
```java
class OrderListItemResponse {
    Long orderId;
    Long demandId;
    String demandTitle;
    Long clientId;
    String clientName;
    Long providerId;
    String providerName;
    BigDecimal reward;
    String status;
    LocalDateTime createdDate;
}
```

### Application: OrderRequestApplicationService

```java
interface OrderRequestApplicationService {
    SubmitOrderIntentResponse submitOrderIntent(Long providerId, CreateOrderRequestRequest request);
    List<OrderRequestSummaryResponse> listDemandOrderRequests(Long clientId, Long demandId, int page, int pageSize);
    long countDemandOrderRequests(Long clientId, Long demandId);
    ApproveOrderRequestResponse approveOrderRequest(Long clientId, Long requestId);
    void rejectOrderRequest(Long clientId, Long requestId, RejectOrderRequest request);
    void cancelOrderRequest(Long providerId, Long requestId);
}
```

### Application: OrderApplicationService

```java
interface OrderApplicationService {
    OrderDetailResponse getOrderDetail(Long userId, Long orderId);
    OrderStatusResponse completeOrder(Long userId, Long orderId);
    CancelOrderResponse cancelOrder(Long userId, Long orderId, CancelOrderRequest request);
    List<OrderListItemResponse> listMyOrders(Long userId, OrderListQuery query);
    long countMyOrders(Long userId, OrderListQuery query);
}
```

### Domain: OrderRequestRepository

```java
interface OrderRequestRepository {
    Optional<OrderRequest> findById(Long requestId);
    List<OrderRequest> findByDemandId(Long demandId, int page, int pageSize);
    long countByDemandId(Long demandId);
    Optional<OrderRequest> findPendingByDemandIdAndProviderId(Long demandId, Long providerId);
    void save(OrderRequest orderRequest);
    boolean existsById(Long requestId);
}
```

### Domain: OrderRepository

```java
interface OrderRepository {
    Optional<Order> findById(Long orderId);
    List<Order> findByClientId(Long clientId, OrderListQuery query);
    List<Order> findByProviderId(Long providerId, OrderListQuery query);
    List<Order> findByUserId(Long userId, OrderListQuery query);
    long countByClientId(Long clientId, String status);
    long countByProviderId(Long providerId, String status);
    Optional<Order> findByDemandIdAndProviderId(Long demandId, Long providerId);
    void save(Order order);
    boolean existsById(Long orderId);
}
```

---

## 四、评价

### 业务说明

评价模块在订单完成后开放，双方可对对方提交星级评分与文字评价。评价结果影响被评价方的信誉展示，并作为平台信任体系的重要依据。评价一经提交不可修改；用户可查看自己发出或收到的全部评价。

### Interface: ReviewController

#### 提交评价

- API:
```http request
POST /api/reviews
```

- Request Body:
```json
{
  "orderId": "long (必填) - 订单ID",
  "toUserId": "long (必填) - 被评价者ID",
  "rating": "integer (必填) - 评分（1-5）",
  "comment": "string (可选) - 评价内容"
}
```

- CreateReviewRequest DTO:
```java
class CreateReviewRequest {
    Long orderId;
    Long toUserId;
    Integer rating;
    String comment;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "评价提交成功",
  "data": {
    "reviewId": "long - 评价ID",
    "orderId": "long - 订单ID",
    "fromUserId": "long - 评价者ID",
    "toUserId": "long - 被评价者ID",
    "rating": "integer - 评分",
    "comment": "string - 评价内容",
    "status": "string - 评价状态（ACTIVE）",
    "createdDate": "datetime - 创建时间"
  }
}
```

- CreateReviewResponse DTO:
```java
class CreateReviewResponse {
    Long reviewId;
    Long orderId;
    Long fromUserId;
    Long toUserId;
    Integer rating;
    String comment;
    String status;
    LocalDateTime createdDate;
}
```

#### 更新评价

- API:
```http request
PUT /api/reviews/{reviewId}
```

- Path Parameter:
```json
{
  "reviewId": "long (必填) - 评价ID"
}
```

- Request Body:
```json
{
  "rating": "integer (必填) - 评分（1-5）",
  "comment": "string (可选) - 评价内容"
}
```

- UpdateReviewRequest DTO:
```java
class UpdateReviewRequest {
    Integer rating;
    String comment;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "评价更新成功",
  "data": {
    "reviewId": "long - 评价ID",
    "rating": "integer - 评分",
    "comment": "string - 评价内容",
    "updatedDate": "datetime - 更新时间"
  }
}
```

- UpdateReviewResponse DTO:
```java
class UpdateReviewResponse {
    Long reviewId;
    Integer rating;
    String comment;
    LocalDateTime updatedDate;
}
```

#### 删除评价

- API:
```http request
DELETE /api/reviews/{reviewId}
```

- Path Parameter:
```json
{
  "reviewId": "long (必填) - 评价ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "评价删除成功",
  "data": null
}
```

#### 获取订单的双方评价

- API:
```http request
GET /api/orders/{orderId}/reviews
```

- Path Parameter:
```json
{
  "orderId": "long (必填) - 订单ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取评价成功",
  "data": {
    "myReview": {
      "reviewId": "long - 评价ID",
      "fromUserId": "long - 评价者ID",
      "fromUserName": "string - 评价者昵称",
      "toUserId": "long - 被评价者ID",
      "toUserName": "string - 被评价者昵称",
      "rating": "integer - 评分",
      "comment": "string - 评价内容",
      "createdDate": "datetime - 创建时间",
      "updatedDate": "datetime - 更新时间"
    },
    "theirReview": {
      "reviewId": "long - 评价ID",
      "fromUserId": "long - 评价者ID",
      "fromUserName": "string - 评价者昵称",
      "toUserId": "long - 被评价者ID",
      "toUserName": "string - 被评价者昵称",
      "rating": "integer - 评分",
      "comment": "string - 评价内容",
      "createdDate": "datetime - 创建时间",
      "updatedDate": "datetime - 更新时间"
    }
  }
}
```

> `myReview` 为当前登录用户发出的评价，`theirReview` 为对方发出的评价，未评价时对应字段为 `null`。

- OrderReviewResponse DTO:
```java
class OrderReviewResponse {
    ReviewDetailResponse myReview;      // 当前用户发出的评价，未评价时为 null
    ReviewDetailResponse theirReview;  // 对方发出的评价，未评价时为 null
}
```

- ReviewDetailResponse DTO:
```java
class ReviewDetailResponse {
    Long reviewId;
    Long fromUserId;
    String fromUserName;
    Long toUserId;
    String toUserName;
    Integer rating;
    String comment;
    LocalDateTime createdDate;
    LocalDateTime updatedDate;
}
```

### Application: ReviewApplicationService

```java
interface ReviewApplicationService {
    CreateReviewResponse createReview(Long fromUserId, CreateReviewRequest request);
    UpdateReviewResponse updateReview(Long userId, Long reviewId, UpdateReviewRequest request);
    void deleteReview(Long userId, Long reviewId);
    OrderReviewResponse getOrderReviews(Long currentUserId, Long orderId);
}
```

### Domain: ReviewRepository

```java
interface ReviewRepository {
    Optional<Review> findById(Long reviewId);
    List<Review> findByOrderId(Long orderId);
    Optional<Review> findByOrderIdAndFromUserId(Long orderId, Long fromUserId);
    boolean existsByOrderIdAndFromUserId(Long orderId, Long fromUserId);
    void save(Review review);
    void deleteById(Long reviewId);
}
```

---

## 五、信用

### 业务说明

每位用户持有一个信用账户，初始满分（100 分）。完成订单触发加分；纠纷败诉、举报成立、频繁取消订单等违规行为触发扣分（具体扣分值由策略模式算法计算）。信用分决定用户在纠纷投票中的投票权重，以及平台部分高权限功能的使用资格。信用变动明细通过 `CreditRecord` 留存可查。

### Interface: CreditController

#### 获取当前用户信用信息

- API:
```http request
GET /api/credits/me
```

- Response:
```json
{
  "code": 2000,
  "message": "获取信用信息成功",
  "data": {
    "userId": "long - 用户ID",
    "creditScore": "number - 当前信用分",
    "level": "string - 信用等级（LOW, MEDIUM, HIGH）",
    "violationCount": "integer - 违规次数",
    "updatedDate": "datetime - 最近更新时间"
  }
}
```

- CreditResponse DTO:
```java
class CreditResponse {
    Long userId;
    BigDecimal creditScore;
    String level;      // LOW, MEDIUM, HIGH
    Integer violationCount;
    LocalDateTime updatedDate;
}
```

#### 获取指定用户信用信息

- API:
```http request
GET /api/credits/{userId}
```

- Path Parameter:
```json
{
  "userId": "long (必填) - 用户ID"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取信用信息成功",
  "data": {
    "userId": "long - 用户ID",
    "creditScore": "number - 当前信用分",
    "level": "string - 信用等级",
    "violationCount": "integer - 违规次数",
    "updatedDate": "datetime - 最近更新时间"
  }
}
```

#### 获取用户信用变动记录

- API:
```http request
GET /api/credits/{userId}/records?page={page}&pageSize={pageSize}
```

- Path Parameter:
```json
{
  "userId": "long (必填) - 用户ID"
}
```

- Query Parameters:
```json
{
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取信用记录成功",
  "data": {
    "items": [
      {
        "recordId": "long - 记录ID",
        "userId": "long - 用户ID",
        "delta": "number - 变动分值（正负）",
        "reason": "string - 变动原因",
        "relatedId": "long - 关联业务ID（订单/评价/纠纷）",
        "createdDate": "datetime - 变动时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- CreditRecordListQuery DTO:
```java
class CreditRecordListQuery {
    int page = 1;
    int pageSize = 10;
}
```

- CreditRecordItemResponse DTO:
```java
class CreditRecordItemResponse {
    Long recordId;
    Long userId;
    BigDecimal delta;
    String reason;
    Long relatedId;
    LocalDateTime createdDate;
}
```

- CreditRecordPageResponse DTO:
```java
class CreditRecordPageResponse {
    List<CreditRecordItemResponse> items;
    Long total;
    int page;
    int pageSize;
}
```

### Application: CreditApplicationService

```java
interface CreditApplicationService {
    CreditResponse getCurrentUserCredit(Long currentUserId);
    CreditResponse getUserCredit(Long userId);
    CreditRecordPageResponse listCreditRecords(Long userId, CreditRecordListQuery query);
}
```

### Domain: CreditRepository

```java
interface CreditRepository {
    Optional<Credit> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    void save(Credit credit);
}
```

### Domain: CreditRecordRepository

```java
interface CreditRecordRepository {
    List<CreditRecord> findByUserId(Long userId, CreditRecordListQuery query);
    long countByUserId(Long userId);
    void save(CreditRecord record);
}
```

---

## 六、纠纷

### 业务说明

订单任意一方对对方不满时，可在订单页发起投诉，进入公众投票阶段；高信用用户可投赞成/反对票；投票期结束后结果打包交给管理员裁定（执行/不执行），具体信用扣分由系统算法决定。

### Interface: DisputeController（用户侧）

#### 发起纠纷投诉

- API:
```http request
POST /api/disputes
```

- 权限: 需登录；仅订单参与方可操作

- Request Body:
```json
{
  "orderId": "long (必填) - 发起投诉的订单ID",
  "reason": "string (必填) - 投诉原因，不超过1000字",
  "imageIds": ["long"] - 证据图片ID列表（可选，来自图片上传接口）
}
```

- CreateDisputeRequest DTO:
```java
class CreateDisputeRequest {
    Long orderId;    // 必填
    String reason;  // 必填，不超过1000字
  List<Long> imageIds;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "投诉发起成功，正在进入公众投票阶段",
  "data": {
    "disputeId": "long - 纠纷ID",
    "orderId": "long - 订单ID",
    "complainantId": "long - 投诉人ID",
    "respondentId": "long - 被投诉人ID",
    "reason": "string - 投诉原因",
    "images": [
      {
        "imageId": "long - 图片ID",
        "url": "string - 图片访问URL"
      }
    ],
    "status": "string - 纠纷状态（OPEN/PROCESSING/RESOLVED/REJECTED）",
    "supportingCount": "integer - 支持票数",
    "opposingCount": "integer - 反对票数",
    "createdDate": "datetime - 发起时间",
    "resolvedDate": "datetime - 解决时间，未解决时为null"
  }
}
```

- DisputeDetailResponse DTO（通用）:
```java
class DisputeDetailResponse {
    Long disputeId;
    Long orderId;
    Long complainantId;
    Long respondentId;
    String reason;
    List<ImageItemResponse> images;
    String resolution;         // 管理员裁定结论，裁定前为null
    DisputeStatus status;      // OPEN / PROCESSING / RESOLVED / REJECTED
    Integer supportingCount;
    Integer opposingCount;
    LocalDateTime createdDate;
    LocalDateTime resolvedDate;
}
```

#### 查看纠纷详情

- API:
```http request
GET /api/disputes/{disputeId}
```

- 权限: 需登录；仅投诉方/被投诉方/高信用用户/管理员可查看

- Path Variable: `disputeId` - 纠纷ID

- Response:
```json
{
  "code": 2000,
  "message": "获取纠纷详情成功",
  "data": {
    "disputeId": "long - 纠纷ID",
    "orderId": "long - 订单ID",
    "complainantId": "long - 投诉人ID",
    "respondentId": "long - 被投诉人ID",
    "reason": "string - 投诉原因",
    "resolution": "string - 裁定结论，裁定前为null",
    "status": "string - 状态",
    "supportingCount": "integer - 支持票数",
    "opposingCount": "integer - 反对票数",
    "createdDate": "datetime - 发起时间",
    "resolvedDate": "datetime - 解决时间"
  }
}
```

#### 查看订单关联的纠纷

- API:
```http request
GET /api/orders/{orderId}/dispute
```

- 权限: 需登录；仅订单参与方可查看

- Path Variable: `orderId` - 订单ID

- Response: 同 DisputeDetailResponse；若无纠纷则 `data` 为 `null`

```json
{
  "code": 2000,
  "message": "获取成功",
  "data": null
}
```

#### 公众投票（高信用用户）

- API:
```http request
POST /api/disputes/{disputeId}/votes
```

- 权限: 需登录；信用等级须达到 GOOD 及以上；不可为纠纷当事人

- Path Variable: `disputeId` - 纠纷ID

- Request Body:
```json
{
  "voteType": "string (必填) - 投票类型：SUPPORT 或 OPPOSE"
}
```

- DisputeVoteRequest DTO:
```java
class DisputeVoteRequest {
    VoteType voteType;  // SUPPORT / OPPOSE
}
```

- Response:
```json
{
  "code": 2000,
  "message": "投票成功",
  "data": {
    "disputeId": "long - 纠纷ID",
    "supportingCount": "integer - 当前支持票数",
    "opposingCount": "integer - 当前反对票数"
  }
}
```

- DisputeVoteSummaryResponse DTO:
```java
class DisputeVoteSummaryResponse {
    Long disputeId;
    Integer supportingCount;
    Integer opposingCount;
}
```

### Interface: DisputeAdminController（管理员侧）

#### 查看待裁定纠纷列表

- API:
```http request
GET /api/admin/disputes
```

- 权限: 管理员

- Query Parameters:
```json
{
  "status": "string (可选) - 过滤状态：OPEN/PROCESSING/RESOLVED/REJECTED，默认PROCESSING",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取纠纷列表成功",
  "data": {
    "items": [
      {
        "disputeId": "long - 纠纷ID",
        "orderId": "long - 订单ID",
        "complainantId": "long - 投诉人ID",
        "respondentId": "long - 被投诉人ID",
        "reason": "string - 投诉原因",
        "status": "string - 状态",
        "supportingCount": "integer - 支持票数",
        "opposingCount": "integer - 反对票数",
        "createdDate": "datetime - 发起时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- DisputeListQuery DTO:
```java
class DisputeListQuery {
    DisputeStatus status = DisputeStatus.PROCESSING;
    int page = 1;
    int pageSize = 10;
}
```

- DisputeListItemResponse DTO:
```java
class DisputeListItemResponse {
    Long disputeId;
    Long orderId;
    Long complainantId;
    Long respondentId;
    String reason;
    DisputeStatus status;
    Integer supportingCount;
    Integer opposingCount;
    LocalDateTime createdDate;
}
```

- DisputePageResponse DTO:
```java
class DisputePageResponse {
    List<DisputeListItemResponse> items;
    Long total;
    int page;
    int pageSize;
}
```

#### 管理员查看纠纷详情（含投票汇总）

- API:
```http request
GET /api/admin/disputes/{disputeId}
```

- 权限: 管理员

- Path Variable: `disputeId` - 纠纷ID

- Response: 同 DisputeDetailResponse（含 `resolution`、`resolvedDate`）

#### 管理员裁定纠纷

- API:
```http request
POST /api/admin/disputes/{disputeId}/adjudicate
```

- 权限: 管理员

- Path Variable: `disputeId` - 纠纷ID

- Request Body:
```json
{
  "decision": "string (必填) - 裁定决定：EXECUTE（执行，系统据此触发信用扣分）或 SKIP（不执行，驳回投诉）",
  "resolution": "string (必填) - 裁定结论说明"
}
```

- DisputeAdjudicateRequest DTO:
```java
class DisputeAdjudicateRequest {
    AdjudicateDecision decision;  // EXECUTE / SKIP
    String resolution;            // 必填，裁定结论说明
}
```

- Response:
```json
{
  "code": 2000,
  "message": "裁定完成",
  "data": {
    "disputeId": "long - 纠纷ID",
    "status": "string - 更新后状态（RESOLVED 或 REJECTED）",
    "resolution": "string - 裁定结论",
    "resolvedDate": "datetime - 裁定时间"
  }
}
```

- DisputeAdjudicateResponse DTO:
```java
class DisputeAdjudicateResponse {
    Long disputeId;
    DisputeStatus status;
    String resolution;
    LocalDateTime resolvedDate;
}
```

### Application: DisputeApplicationService

```java
interface DisputeApplicationService {
    DisputeDetailResponse createDispute(CreateDisputeRequest request, Long currentUserId);
    DisputeDetailResponse getDispute(Long disputeId, Long currentUserId);
    DisputeDetailResponse getDisputeByOrderId(Long orderId, Long currentUserId);
    DisputeVoteSummaryResponse vote(Long disputeId, DisputeVoteRequest request, Long currentUserId);
    DisputePageResponse listDisputesForAdmin(DisputeListQuery query);
    DisputeDetailResponse getDisputeForAdmin(Long disputeId);
    DisputeAdjudicateResponse adjudicate(Long disputeId, DisputeAdjudicateRequest request, Long adminId);
}
```

### Domain: DisputeRepository

```java
interface DisputeRepository {
    Optional<Dispute> findById(Long disputeId);
    Optional<Dispute> findByOrderId(Long orderId);
    boolean existsByOrderId(Long orderId);
    List<Dispute> findByStatus(DisputeStatus status, DisputeListQuery query);
    long countByStatus(DisputeStatus status);
    void save(Dispute dispute);
}
```

### Domain: DisputeVoteRepository

```java
interface DisputeVoteRepository {
    boolean existsByDisputeIdAndVoterId(Long disputeId, Long voterId);
    void save(DisputeVote vote);
}
```

---

## 七、举报

### 业务说明

用户可对内容（CONTENT）、评论（COMMENT）或纠纷（DISPUTE）发起举报，提交举报理由；举报信息打包交给管理员，管理员裁定执行或不执行（信用扣分由系统算法决定）。

### Interface: ReportController（用户侧）

#### 提交举报

- API:
```http request
POST /api/reports
```

- 权限: 需登录

- Request Body:
```json
{
  "targetId": "long (必填) - 被举报内容ID",
  "targetType": "string (必填) - 被举报内容类型：CONTENT / COMMENT / DISPUTE",
  "reason": "string (必填) - 举报原因，不超过500字",
  "imageIds": ["long"] - 证据图片ID列表（可选，来自图片上传接口）
}
```

- CreateReportRequest DTO:
```java
class CreateReportRequest {
    Long targetId;      // 必填
    TargetType targetType;  // CONTENT / COMMENT / DISPUTE
    String reason;      // 必填，不超过500字
  List<Long> imageIds;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "举报提交成功，我们将尽快处理",
  "data": {
    "reportId": "long - 举报ID",
    "targetId": "long - 被举报内容ID",
    "targetType": "string - 被举报内容类型",
    "reason": "string - 举报原因",
    "images": [
      {
        "imageId": "long - 图片ID",
        "url": "string - 图片访问URL"
      }
    ],
    "status": "string - 举报状态（OPEN）",
    "createdDate": "datetime - 提交时间"
  }
}
```

- ReportDetailResponse DTO（通用）:
```java
class ReportDetailResponse {
    Long reportId;
    Long reportedUserId;    // 被举报用户ID（内容作者）
    Long reporterUserId;    // 举报人ID
    Long targetId;
    TargetType targetType;  // CONTENT / COMMENT / DISPUTE
    String reason;
    List<ImageItemResponse> images;
    ReportStatus status;    // OPEN / RESOLVED / REJECTED
    LocalDateTime createdDate;
    LocalDateTime resolvedDate;
}
```

---

## 九、图片

### 业务说明

图片模块是跨域公共能力，统一承载图片元数据与文件生命周期。业务对象（头像、需求附图、纠纷证据、举报证据）只关联 `imageId`，避免重复上传与冗余存储。

### Interface: ImageController

#### 上传图片

- API:
```http request
POST /api/images
```

- 权限: 需登录

- Request Body:
```json
{
  "fileName": "string (必填) - 文件名",
  "mimeType": "string (必填) - MIME类型，仅支持 image/*",
  "size": "long (必填) - 文件大小（字节），上限10MB",
  "base64Content": "string (必填) - 图片Base64内容"
}
```

- UploadImageRequest DTO:
```java
class UploadImageRequest {
    String fileName;
    String mimeType;
    Long size;
    String base64Content;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "上传成功",
  "data": {
    "imageId": "long - 图片ID",
    "url": "string - 图片访问URL",
    "name": "string - 文件名",
    "size": "long - 文件大小（字节）",
    "mimeType": "string - MIME类型",
    "uploadedDate": "datetime - 上传时间"
  }
}
```

#### 获取图片元数据

- API:
```http request
GET /api/images/{imageId}
```

- 权限: 需登录

- Path Variable: `imageId` - 图片ID

- Response: 同 `ImageItemResponse`

#### 删除图片

- API:
```http request
DELETE /api/images/{imageId}
```

- 权限: 需登录；仅上传者或管理员可删除

- Path Variable: `imageId` - 图片ID

- Response:
```json
{
  "code": 2000,
  "message": "图片删除成功",
  "data": null
}
```

- ImageItemResponse DTO（通用）:
```java
class ImageItemResponse {
    Long imageId;
    String url;
    String name;
    Long size;
    String mimeType;
    String description;
    LocalDateTime uploadedDate;
}
```

### Application: ImageApplicationService

```java
interface ImageApplicationService {
    ImageItemResponse upload(UploadImageRequest request, Long currentUserId);
    ImageItemResponse getById(Long imageId, Long currentUserId);
    void delete(Long imageId, Long currentUserId);
}
```

### Domain: ImageRepository

```java
interface ImageRepository {
    Optional<Image> findById(Long imageId);
    void save(Image image);
    void deleteById(Long imageId);
}
```

### Interface: ReportAdminController（管理员侧）

#### 查看举报列表

- API:
```http request
GET /api/admin/reports
```

- 权限: 管理员

- Query Parameters:
```json
{
  "status": "string (可选) - 过滤状态：OPEN/RESOLVED/REJECTED，默认OPEN",
  "targetType": "string (可选) - 过滤类型：CONTENT/COMMENT/DISPUTE",
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认10"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取举报列表成功",
  "data": {
    "items": [
      {
        "reportId": "long - 举报ID",
        "reportedUserId": "long - 被举报用户ID",
        "reporterUserId": "long - 举报人ID",
        "targetId": "long - 被举报内容ID",
        "targetType": "string - 内容类型",
        "reason": "string - 举报原因",
        "status": "string - 状态",
        "createdDate": "datetime - 提交时间"
      }
    ],
    "total": "long - 总数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- ReportListQuery DTO:
```java
class ReportListQuery {
    ReportStatus status = ReportStatus.OPEN;
    TargetType targetType;  // 可选过滤
    int page = 1;
    int pageSize = 10;
}
```

- ReportListItemResponse DTO:
```java
class ReportListItemResponse {
    Long reportId;
    Long reportedUserId;
    Long reporterUserId;
    Long targetId;
    TargetType targetType;
    String reason;
    ReportStatus status;
    LocalDateTime createdDate;
}
```

- ReportPageResponse DTO:
```java
class ReportPageResponse {
    List<ReportListItemResponse> items;
    Long total;
    int page;
    int pageSize;
}
```

#### 管理员查看举报详情

- API:
```http request
GET /api/admin/reports/{reportId}
```

- 权限: 管理员

- Path Variable: `reportId` - 举报ID

- Response: 同 ReportDetailResponse

#### 管理员裁定举报

- API:
```http request
POST /api/admin/reports/{reportId}/adjudicate
```

- 权限: 管理员

- Path Variable: `reportId` - 举报ID

- Request Body:
```json
{
  "decision": "string (必填) - 裁定决定：EXECUTE（执行，系统触发对被举报用户的信用扣分）或 SKIP（不执行，驳回举报）",
  "resolution": "string (必填) - 裁定结论说明"
}
```

- ReportAdjudicateRequest DTO:
```java
class ReportAdjudicateRequest {
    AdjudicateDecision decision;  // EXECUTE / SKIP（与 Dispute 共用枚举）
    String resolution;            // 必填
}
```

- Response:
```json
{
  "code": 2000,
  "message": "裁定完成",
  "data": {
    "reportId": "long - 举报ID",
    "status": "string - 更新后状态（RESOLVED 或 REJECTED）",
    "resolution": "string - 裁定结论",
    "resolvedDate": "datetime - 裁定时间"
  }
}
```

- ReportAdjudicateResponse DTO:
```java
class ReportAdjudicateResponse {
    Long reportId;
    ReportStatus status;
    String resolution;
    LocalDateTime resolvedDate;
}
```

### Application: ReportApplicationService

```java
interface ReportApplicationService {
    ReportDetailResponse createReport(CreateReportRequest request, Long currentUserId);
    ReportPageResponse listReportsForAdmin(ReportListQuery query);
    ReportDetailResponse getReportForAdmin(Long reportId);
    ReportAdjudicateResponse adjudicate(Long reportId, ReportAdjudicateRequest request, Long adminId);
}
```

### Domain: ReportRepository

```java
interface ReportRepository {
    Optional<Report> findById(Long reportId);
    boolean existsByReporterUserIdAndTargetIdAndTargetType(Long reporterUserId, Long targetId, TargetType targetType);
    List<Report> findByStatusAndTargetType(ReportListQuery query);
    long countByStatusAndTargetType(ReportListQuery query);
    void save(Report report);
}
```

---

## 八、消息

### 业务说明

消息模块支持用户间私信（TEXT），以及订单、评价、纠纷相关的系统通知（ORDER_NOTIFICATION / REVIEW_NOTIFICATION / DISPUTE_NOTIFICATION / SYSTEM_NOTIFICATION）。消息按"会话（Conversation）"组织，同一对用户共享一个会话。

### Interface: MessageController

#### 发送消息

- API:
```http request
POST /api/messages
```

- 权限: 需登录

- Request Body:
```json
{
  "receiverId": "long (必填) - 接收者用户ID",
  "content": "string (必填) - 消息内容，不超过2000字",
  "messageType": "string (可选) - 消息类型，默认 TEXT；枚举：TEXT / ORDER_NOTIFICATION / REVIEW_NOTIFICATION / DISPUTE_NOTIFICATION / SYSTEM_NOTIFICATION",
  "referencedId": "long (可选) - 关联业务ID（订单/评价/纠纷等）"
}
```

- SendMessageRequest DTO:
```java
class SendMessageRequest {
    Long receiverId;            // 必填
    String content;             // 必填，不超过2000字
    MessageType messageType = MessageType.TEXT;
    Long referencedId;          // 可选
}
```

- Response:
```json
{
  "code": 2000,
  "message": "消息发送成功",
  "data": {
    "messageId": "long - 消息ID",
    "conversationId": "long - 会话ID",
    "senderId": "long - 发送者ID",
    "receiverId": "long - 接收者ID",
    "content": "string - 消息内容",
    "messageType": "string - 消息类型",
    "referencedId": "long - 关联业务ID",
    "status": "string - 消息状态（UNREAD）",
    "createdDate": "datetime - 发送时间"
  }
}
```

- MessageDetailResponse DTO（通用）:
```java
class MessageDetailResponse {
    Long messageId;
    Long conversationId;
    Long senderId;
    Long receiverId;
    String content;
    MessageType messageType;    // TEXT / ORDER_NOTIFICATION / REVIEW_NOTIFICATION / DISPUTE_NOTIFICATION / SYSTEM_NOTIFICATION
    Long referencedId;
    MessageStatus status;       // UNREAD / READ / DELETED / RECALLED
    LocalDateTime createdDate;
    LocalDateTime readDate;
}
```

#### 获取会话列表

- API:
```http request
GET /api/conversations
```

- 权限: 需登录

- Query Parameters:
```json
{
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认20"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取会话列表成功",
  "data": {
    "items": [
      {
        "conversationId": "long - 会话ID",
        "otherUserId": "long - 对方用户ID",
        "otherUserNickname": "string - 对方昵称",
        "lastMessageContent": "string - 最后一条消息内容（截断）",
        "lastMessageDate": "datetime - 最后消息时间",
        "unreadCount": "integer - 未读消息数"
      }
    ],
    "total": "long - 总会话数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- ConversationListItemResponse DTO:
```java
class ConversationListItemResponse {
    Long conversationId;
    Long otherUserId;
    String otherUserNickname;
    String lastMessageContent;
    LocalDateTime lastMessageDate;
    Integer unreadCount;
}
```

- ConversationPageResponse DTO:
```java
class ConversationPageResponse {
    List<ConversationListItemResponse> items;
    Long total;
    int page;
    int pageSize;
}
```

#### 获取会话消息列表

- API:
```http request
GET /api/conversations/{conversationId}/messages
```

- 权限: 需登录；仅会话参与方可查看

- Path Variable: `conversationId` - 会话ID

- Query Parameters:
```json
{
  "page": "integer (可选) - 页码，默认1",
  "pageSize": "integer (可选) - 每页数量，默认20"
}
```

- Response:
```json
{
  "code": 2000,
  "message": "获取消息列表成功",
  "data": {
    "items": [
      {
        "messageId": "long - 消息ID",
        "conversationId": "long - 会话ID",
        "senderId": "long - 发送者ID",
        "receiverId": "long - 接收者ID",
        "content": "string - 消息内容",
        "messageType": "string - 消息类型",
        "referencedId": "long - 关联业务ID",
        "status": "string - 消息状态",
        "createdDate": "datetime - 发送时间",
        "readDate": "datetime - 阅读时间"
      }
    ],
    "total": "long - 总消息数",
    "page": "integer - 当前页码",
    "pageSize": "integer - 每页数量"
  }
}
```

- MessagePageResponse DTO:
```java
class MessagePageResponse {
    List<MessageDetailResponse> items;
    Long total;
    int page;
    int pageSize;
}
```

#### 标记消息已读

- API:
```http request
PATCH /api/messages/{messageId}/read
```

- 权限: 需登录；仅消息接收方可操作

- Path Variable: `messageId` - 消息ID

- Response:
```json
{
  "code": 2000,
  "message": "消息已标记为已读",
  "data": {
    "messageId": "long - 消息ID",
    "status": "string - 消息状态（READ）",
    "readDate": "datetime - 阅读时间"
  }
}
```

- MessageReadResponse DTO:
```java
class MessageReadResponse {
    Long messageId;
    MessageStatus status;
    LocalDateTime readDate;
}
```

#### 标记会话全部已读

- API:
```http request
PATCH /api/conversations/{conversationId}/read-all
```

- 权限: 需登录；仅会话参与方可操作

- Path Variable: `conversationId` - 会话ID

- Response:
```json
{
  "code": 2000,
  "message": "会话消息已全部标记为已读",
  "data": {
    "conversationId": "long - 会话ID",
    "readCount": "integer - 本次标记已读的消息数量"
  }
}
```

#### 撤回消息

- API:
```http request
PATCH /api/messages/{messageId}/recall
```

- 权限: 需登录；仅消息发送方可操作；发送后2分钟内有效

- Path Variable: `messageId` - 消息ID

- Response:
```json
{
  "code": 2000,
  "message": "消息撤回成功",
  "data": {
    "messageId": "long - 消息ID",
    "status": "string - 消息状态（RECALLED）"
  }
}
```

#### 删除消息（仅对自己隐藏）

- API:
```http request
DELETE /api/messages/{messageId}
```

- 权限: 需登录；仅消息发送方或接收方可操作

- Path Variable: `messageId` - 消息ID

- Response:
```json
{
  "code": 2000,
  "message": "消息已删除",
  "data": null
}
```

#### 获取未读消息总数

- API:
```http request
GET /api/messages/unread-count
```

- 权限: 需登录

- Response:
```json
{
  "code": 2000,
  "message": "获取成功",
  "data": {
    "unreadCount": "integer - 未读消息总数"
  }
}
```

### Application: MessageApplicationService

```java
interface MessageApplicationService {
    MessageDetailResponse sendMessage(SendMessageRequest request, Long currentUserId);
    ConversationPageResponse listConversations(Long currentUserId, int page, int pageSize);
    MessagePageResponse listMessages(Long conversationId, Long currentUserId, int page, int pageSize);
    MessageReadResponse markAsRead(Long messageId, Long currentUserId);
    void markConversationAllRead(Long conversationId, Long currentUserId);
    MessageDetailResponse recallMessage(Long messageId, Long currentUserId);
    void deleteMessage(Long messageId, Long currentUserId);
    int getUnreadCount(Long currentUserId);
}
```

### Domain: MessageRepository

```java
interface MessageRepository {
    Optional<Message> findById(Long messageId);
    List<Message> findByConversationId(Long conversationId, int page, int pageSize);
    long countByConversationId(Long conversationId);
    List<Message> findUnreadByReceiverId(Long receiverId, Long conversationId);
    int countUnreadByReceiverId(Long receiverId);
    void save(Message message);
}
```

### Domain: ConversationRepository

```java
interface ConversationRepository {
    Optional<Conversation> findById(Long conversationId);
    Optional<Conversation> findByUserIds(Long userId1, Long userId2);
    List<Conversation> findByUserId(Long userId, int page, int pageSize);
    long countByUserId(Long userId);
    void save(Conversation conversation);
}
```

---

## 九、图片

### 业务说明

图片模块是跨域公共能力，统一承载图片元数据与文件生命周期。业务对象（头像、需求附图、纠纷证据、举报证据）只关联 `imageId`，避免重复上传与冗余存储。

### Interface: ImageController

#### 上传图片

- API:
```http request
POST /api/images
```

- 权限: 需登录

- Request Body:
```json
{
  "fileName": "string (必填) - 文件名",
  "mimeType": "string (必填) - MIME类型，仅支持 image/*",
  "size": "long (必填) - 文件大小（字节），上限10MB",
  "base64Content": "string (必填) - 图片Base64内容"
}
```

- UploadImageRequest DTO:
```java
class UploadImageRequest {
    String fileName;
    String mimeType;
    Long size;
    String base64Content;
}
```

- Response:
```json
{
  "code": 2000,
  "message": "上传成功",
  "data": {
    "imageId": "long - 图片ID",
    "url": "string - 图片访问URL",
    "name": "string - 文件名",
    "size": "long - 文件大小（字节）",
    "mimeType": "string - MIME类型",
    "uploadedDate": "datetime - 上传时间"
  }
}
```

#### 获取图片元数据

- API:
```http request
GET /api/images/{imageId}
```

- 权限: 需登录

- Path Variable: `imageId` - 图片ID

- Response: 同 `ImageItemResponse`

#### 删除图片

- API:
```http request
DELETE /api/images/{imageId}
```

- 权限: 需登录；仅上传者或管理员可删除

- Path Variable: `imageId` - 图片ID

- Response:
```json
{
  "code": 2000,
  "message": "图片删除成功",
  "data": null
}
```

- ImageItemResponse DTO（通用）:
```java
class ImageItemResponse {
    Long imageId;
    String url;
    String name;
    Long size;
    String mimeType;
    String description;
    LocalDateTime uploadedDate;
}
```

### Application: ImageApplicationService

```java
interface ImageApplicationService {
    ImageItemResponse upload(UploadImageRequest request, Long currentUserId);
    ImageItemResponse getById(Long imageId, Long currentUserId);
    void delete(Long imageId, Long currentUserId);
}
```

### Domain: ImageRepository

```java
interface ImageRepository {
    Optional<Image> findById(Long imageId);
    void save(Image image);
    void deleteById(Long imageId);
}
```