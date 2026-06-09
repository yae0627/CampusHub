# Bug 修复日志

## Bug #1: 评价创建状态检查错误

**文件**: `backend/src/main/java/com/campushub/campusbackend/application/review/impl/ReviewApplicationServiceImpl.java`  
**行号**: 61  
**发现日期**: 2026-05-28  
**严重程度**: 阻塞（Blocker）—— 评价功能完全不可用

### 问题描述

`createReview` 方法在检查订单状态时，错误地要求订单状态为 `COMPLETED` 才能创建评价：

```java
// 修复前
if (order.getStatus() != OrderStatus.COMPLETED) {
    throw new BusinessException(ErrorCode.ORDER_NOT_COMPLETED);
}
```

### 根因分析

订单状态机设计如下：

```
IN_PROGRESS → PENDING_REVIEW → COMPLETED
   (进行中)    (待评价，双方确认完成)   (已完成，双方评价完毕)
```

1. 双方都调用 `completeOrder` 后，`Order.confirmComplete()` 将状态设为 `PENDING_REVIEW`
2. 此时用户才能创建评价（`createReview`）
3. 通过事件监听器 `OrderReviewEventListener`，评价创建后会调用 `Order.confirmReview()`
4. 双方都评价完后，订单状态才变为 `COMPLETED`

原代码要求 `COMPLETED` 才能创建评价，但 `COMPLETED` 状态只有在双方都评价完才会达到，形成死锁——**永远无法创建任何评价**。

### 修复

```java
// 修复后
if (order.getStatus() != OrderStatus.PENDING_REVIEW) {
    throw new BusinessException(ErrorCode.ORDER_NOT_COMPLETED);
}
```

---

## Bug #2: 需求状态更新死代码

**文件**: `backend/src/main/java/com/campushub/campusbackend/application/order/impl/OrderApplicationServiceImpl.java`  
**行号**: 147  
**发现日期**: 2026-05-28  
**严重程度**: 高（High）—— 需求完成状态永远无法自动更新

### 问题描述

`completeOrder` 方法在双方确认完成后，尝试将需求状态设为 `COMPLETED`，但使用了错误的判断条件：

```java
// 修复前
if (order.getStatus() == OrderStatus.COMPLETED) {
    contentRepository.findDemandById(order.getDemandId()).ifPresent(demand -> {
        demand.setDemandStatus(DemandStatus.COMPLETED);
        contentRepository.saveDemand(demand);
    });
}
```

### 根因分析

`order.confirmComplete()` 执行后，订单状态只会是：
- `IN_PROGRESS`：只有一方确认完成
- `PENDING_REVIEW`：双方都确认完成

**永远不会是 `COMPLETED`**。`COMPLETED` 状态由 `Order.confirmReview()` 在双方评价完后设置（通过 `OrderReviewEventListener` 触发）。

因此这段需求状态更新代码是死代码，需求完成后的 `demandStatus` 永远不会被自动更新为 `COMPLETED`。

### 修复

```java
// 修复后
if (order.getStatus() == OrderStatus.PENDING_REVIEW) {
    contentRepository.findDemandById(order.getDemandId()).ifPresent(demand -> {
        demand.setDemandStatus(DemandStatus.COMPLETED);
        contentRepository.saveDemand(demand);
    });
}
```

---

## Bug #3: 评价保存后 ID 丢失

**文件**: `backend/src/main/java/com/campushub/campusbackend/application/review/impl/ReviewApplicationServiceImpl.java`  
**行号**: 79-80  
**发现日期**: 2026-05-28  
**严重程度**: 高（High）—— 评价创建返回的 response 缺少数据库生成的 ID

### 问题描述

`createReview` 调用 `reviewRepository.save()` 后丢弃了返回值，导致领域对象未获得数据库生成的 `reviewId`：

```java
// 修复前
Review review = new Review(request.getOrderId(), currentUserId, toUserId, request.getScore(), comment);
reviewRepository.save(review);  // 返回值被丢弃
domainEventPublisher.publish(new ReviewCreatedEvent(
    review.getReviewId(),  // ← null！数据库生成的 ID 未回填
    ...
));
...
response.setReviewId(review.getReviewId());  // ← null
```

### 根因分析

`MysqlReviewRepository.save()` 会将领域对象转换为 JPA 实体后保存，再通过 `toDomain()` 将保存后的实体（带有自增 ID）转回领域对象返回。调用方丢弃了返回值，导致后续使用的 `review` 对象 `reviewId` 为 null。

由于之前 Bug #1 导致 `createReview` 直接抛异常，这个 null ID 问题被掩盖了。修复 Bug #1 后，该问题在全链路集成测试中暴露。

### 修复

```java
// 修复后
Review review = new Review(request.getOrderId(), currentUserId, toUserId, request.getScore(), comment);
review = reviewRepository.save(review);  // 捕获返回值，获得自增 ID
```

---

## Bug #4: 订单 pendingReviewFlag 持久化断层

**文件**: 共 3 个文件  
- `backend/.../domain/order/model/Order.java` — 缺少 getter/setter  
- `backend/.../infrastructure/order/jpa/OrderJpaEntity.java` — 缺少 JPA 字段映射  
- `backend/.../infrastructure/order/persistence/MysqlOrderRepository.java` — `toEntity()`/`toDomain()` 未映射  
**发现日期**: 2026-05-28  
**严重程度**: 阻塞（Blocker）—— 双方评价后订单状态无法流转到 COMPLETED

### 问题描述

`Order.confirmReview()` 依赖 `pendingReviewFlag` 位标志来实现"双方评价完才转移状态"的机制。但该字段在 JPA 实体和仓储映射中完全缺失，导致确认评价的位标志**从未被写入数据库**。

具体缺失链条：

| 位置 | 缺失内容 |
|------|---------|
| `Order.java` | 有字段声明但无 `getPendingReviewFlag()`/`setPendingReviewFlag()` |
| `OrderJpaEntity.java` | 无 `pending_review_flag` 列映射 |
| `MysqlOrderRepository.toEntity()` | 未将 `pendingReviewFlag` 写入 JPA 实体 |
| `MysqlOrderRepository.toDomain()` | 未从 JPA 实体读取 `pendingReviewFlag` |

### 根因分析

每次评价创建触发 `OrderReviewEventListener.onReviewCreated()`：
1. 从数据库加载 Order → `pendingReviewFlag` 始终为 0
2. 调用 `order.confirmReview(userId)` → 设置位标志（如 `1` 或 `2`）
3. `orderRepository.save(order)` → 位标志未被持久化
4. 下一次评价时从步骤 1 重新开始 → `pendingReviewFlag` 再次为 0

每个评价都以为自己是"第一个"，`pendingReviewFlag` 永远达不到 `3`（双方），状态永远停留在 `PENDING_REVIEW`。

### 修复

**Order.java** — 添加 getter/setter：
```java
public int getPendingReviewFlag() { return pendingReviewFlag; }
public void setPendingReviewFlag(int pendingReviewFlag) { ... }
```

**OrderJpaEntity.java** — 添加列映射：
```java
@Column(name = "pending_review_flag", nullable = false)
private int pendingReviewFlag;
```

**MysqlOrderRepository.java** — toDomain() 和 toEntity() 中添加双向映射：
```java
// toDomain()
order.setPendingReviewFlag(entity.getPendingReviewFlag());
// toEntity()
entity.setPendingReviewFlag(order.getPendingReviewFlag());
```

---

## Bug #5: 纠纷创建未触发订单状态流转

**文件**: `backend/.../application/dispute/impl/DisputeApplicationServiceImpl.java`  
**行号**: 97（`disputeRepository.save()` 之后）  
**发现日期**: 2026-05-28  
**严重程度**: 高（High）—— 创建纠纷后订单仍为 IN_PROGRESS，未进入 IN_DISPUTE

### 问题描述

`createDispute` 保存纠纷后，没有调用 `order.markDisputed()` 将订单状态流转至 `IN_DISPUTE`：

```java
// 修复前
disputeRepository.save(dispute);
// ← 缺少 order.markDisputed()
// ← 缺少 orderRepository.save(order)

CreateDisputeResponse response = new CreateDisputeResponse();
```

### 根因分析

订单状态机设计了 `IN_DISPUTE` 状态用于标记纠纷中的订单，`markDisputed()` 方法是唯一的状态入口（前提条件：订单必须为 `IN_PROGRESS`）。但 `createDispute` 没有调用该方法，导致纠纷创建后订单仍显示为 `IN_PROGRESS`，其他业务流程（取消、完成）的状态检查也会被绕过。

同时，`createDispute` 属于 `DisputeApplicationService`，直接操作 `Order` 违反了服务边界。按照项目已有的 `ReviewCreatedEvent → OrderReviewEventListener` 事件驱动模式，纠纷创建也应通过事件解耦。

### 修复

**第一步**：新建 `DisputeCreatedEvent` 领域事件，携带 `disputeId`、`orderId`、双方 ID。

**第二步**：重构 `OrderReviewEventListener` → `OrderStateEventListener`，新增 `onDisputeCreated` 处理纠纷事件：

```java
@EventListener
@Transactional
public void onDisputeCreated(DisputeCreatedEvent event) {
    Order order = orderRepository.findById(event.getOrderId()).orElseThrow(...);
    order.markDisputed();
    orderRepository.save(order);
}
```

**第三步**：`createDispute` 中删除直接的 `Order` 操作，改为发布事件：

```java
// 修复后
disputeRepository.save(dispute);
eventPublisher.publish(new DisputeCreatedEvent(
    dispute.getDisputeId(), dispute.getOrderId(),
    dispute.getComplainantId(), dispute.getRespondentId()
));
```

### 架构收益

```
之前：DisputeService ──直接调用──→ order.markDisputed()   （耦合）
       OrderReviewEventListener ──只处理──→ ReviewCreatedEvent

之后：DisputeService ──发布──→ DisputeCreatedEvent ──→ ┐
       ReviewService  ──发布──→ ReviewCreatedEvent  ──→ ┤
                                                        │
       OrderStateEventListener ──统一处理──→ confirmReview() / markDisputed()
```

---

## Bug #6: DemandContent 评论计数丢失与被覆盖

**文件**: `backend/.../infrastructure/content/persistence/MysqlContentRepository.java`  
**行号**: 175（toDemand 末尾）、228-229（toEntity）  
**发现日期**: 2026-05-28  
**严重程度**: 中（Medium）—— 需求的评论计数和点赞计数功能损坏

### 问题描述

`toDemand()` 未映射 `commentCount`，导致从数据库读取的评论计数丢失。同时 `toEntity(DemandContent)` 将 `commentCount` 硬编码为 `0L`，每次保存都清零：

```java
// 修复前 — toDemand()
demand.setFavoriteCount(entity.getFavoriteCount());
// ← 缺少 demand.setCommentCount(entity.getCommentCount());
demand.setStatus(entity.getStatus());

// 修复前 — toEntity(DemandContent)
entity.setLikeCount(0L);         // 硬编码 0
entity.setCommentCount(0L);       // 硬编码 0，每次保存都清零
entity.setViewCount(demand.getViewCount());
```

### 根因分析

对比 `InformationContent` 的映射（`toInformation()` 正确设置了 `commentCount` 和 `likeCount`，`toEntity(InformationContent)` 正确读取了域对象的值），`DemandContent` 的映射遗漏了 `commentCount`。可能是因为最初实现时需求还不支持评论功能，后来加了评论但没有同步更新映射。

由于 `commentCount` 存储在 `Content` 基类中（两个子类共享），`ContentJpaEntity` 中也有对应的数据库列，映射缺失导致读写都不经过该字段。

### 修复

**toDemand()** — 添加缺失的映射：
```java
demand.setCommentCount(entity.getCommentCount());
```

**toEntity(DemandContent)** — 使用域对象的值：
```java
entity.setCommentCount(demand.getCommentCount());
```

---

## Bug #7: DisputeVote version 未持久化

**文件**: `backend/.../infrastructure/dispute/persistence/MysqlDisputeVoteRepository.java`  
**行号**: 78（toEntity 末尾）  
**发现日期**: 2026-05-28  
**严重程度**: 低（Low）—— 乐观锁 version 字段在保存时丢失

### 问题描述

`toEntity()` 未将 `vote.getVersion()` 写入 JPA 实体：

```java
// 修复前
entity.setCreatedDate(vote.getCreatedDate());
// ← 缺少 entity.setVersion(vote.getVersion());
return entity;
```

`toDomain()` 正确读取了 `entity.getVersion()`，因此读取方向无误。但保存方向丢失，如果 JPA 实体的 `@Version` 注解依赖域对象传入的 version 进行乐观锁检查，该检查会失效。

### 修复

```java
entity.setVersion(vote.getVersion());
```

---

## Bug #8: 资讯/需求列表缺少当前用户点赞收藏状态

**文件**: 共 6 个文件  
- `backend/.../dto/response/InformationListItemResponse.java` — 缺少 `liked`、`favorited` 字段  
- `backend/.../dto/response/InformationDetailResponse.java` — 缺少 `liked` 字段  
- `backend/.../dto/response/DemandListItemResponse.java` — 缺少 `favorited` 字段  
- `backend/.../service/ContentApplicationService.java` — 列表接口缺少 `currentUserId` 参数  
- `backend/.../impl/ContentApplicationServiceImpl.java` — 列表构建未查询用户个人状态  
- `backend/.../interfaces/content/ContentController.java` — 列表接口未传递 `currentUserId`  
**发现日期**: 2026-05-29  
**严重程度**: 高（High）—— 点赞/收藏后刷新页面状态丢失

### 问题描述

点赞和收藏功能虽能正常写入数据库，但后端列表接口只返回了总计数（`likeCount`、`favoriteCount`），没有返回**当前用户的个人状态标记**（`liked`、`favorited`），导致：

1. 用户点击点赞 → UI 乐观更新显示 👍1（本地状态）
2. 刷新页面 → 点赞数显示为计数，但点赞图标不亮（因为后端没返回 `liked`）
3. 资讯详情缺少 `liked` 字段，点赞按钮状态完全依赖前端乐观更新
4. 需求列表缺少 `favorited` 字段，收藏状态无法显示

### 根因分析

后端已有完整的基础设施判断用户状态：
- `informationLikeRepository.existsByUserIdAndContentId(userId, contentId)` — 判断是否已点赞
- `favoriteRepository.existsByUserIdAndContentId(userId, contentId)` — 判断是否已收藏（详情接口已在使用）

但列表接口存在两处缺失：
1. **DTO 缺少字段**：`InformationListItemResponse` 无 `liked`/`favorited`，`InformationDetailResponse` 无 `liked`，`DemandListItemResponse` 无 `favorited`
2. **列表接口无用户上下文**：`listInformation`/`listDemands`/`listUserInformation`/`listUserDemands` 方法签名不接受 `currentUserId`，无法查询用户个人状态

### 修复

**DTO 层**：
```java
// InformationListItemResponse — 添加字段
private Boolean liked;
private Boolean favorited;

// InformationDetailResponse — 添加字段
private Boolean liked;

// DemandListItemResponse — 添加字段
private Boolean favorited;
```

**接口层**（`ContentApplicationService.java`）：
```java
// 修复前
InformationPageResponse listInformation(InformationListQuery query);
DemandPageResponse listDemands(DemandListQuery query);
// 修复后
InformationPageResponse listInformation(InformationListQuery query, Long currentUserId);
DemandPageResponse listDemands(DemandListQuery query, Long currentUserId);
// listUserInformation、listUserDemands 同步修改
```

**服务层**（`ContentApplicationServiceImpl.java`）：
```java
// 列表构建循环中添加
item.setLiked(currentUserId != null
    && informationLikeRepository.existsByUserIdAndContentId(currentUserId, contentId));
item.setFavorited(currentUserId != null
    && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
```

**控制器层**（`ContentController.java`）：
```java
// 从 Authorization header 提取 currentUserId（未登录时为 null）
Long currentUserId = resolveCurrentUserId(authorizationHeader);
InformationPageResponse response = contentApplicationService.listInformation(query, currentUserId);
```

### 补充修复：列表缺少 authorName

四个列表构建方法（`listDemands`、`listInformation`、`listUserDemands`、`listUserInformation`）均未设置 `authorName` 字段。虽然 DTO 中已有该字段，但 service 构建响应时遗漏了 `setAuthorName(resolveAuthorName(...))` 调用。已在本次修复中补充。

---

## Bug #9: 前端个人空间 "current" 用户 ID 解析 500 错误

**文件**: `frontend/src/services/userApi.js`  
**发现日期**: 2026-05-29  
**严重程度**: 阻塞（Blocker）—— 已登录用户访问个人空间页面全报 500

### 问题描述

访问个人空间页面时，浏览器控制台连续报 500 错误：
```
GET /api/users/current           → 500
GET /api/users/current/favorites → 500
```

### 根因分析

`PersonalSpaceView.vue` 第 39 行：
```javascript
const userId = computed(() => route.params.userId || "current");
```

当路由为 `/personal-space`（无 `userId` 路径参数）时，`userId` 取值为字符串 `"current"`。该值直接传入 `getUserProfile`、`getUserFavorites` 等函数，拼接到 URL 路径中：
```
/api/users/current          → @PathVariable Long userId → NumberFormatException
/api/users/current/favorites → @PathVariable Long userId → NumberFormatException
```

后端 `UserController.getUserProfile(@PathVariable Long userId)` 要求 `Long` 类型，Spring 无法将 `"current"` 解析为数字，抛出 `NumberFormatException` → 500。

`userApi.js` 中已有 `resolveCurrentUserId()` 辅助函数，但该函数只在 `fallbackUserId` 为 falsy 时才从 localStorage 读取，而 `"current"` 是 truthy 字符串，直接被返回。

### 修复

**`resolveCurrentUserId()`** — 识别 `"current"` 和 `"self"` 关键字：
```javascript
// 修复前
function resolveCurrentUserId(fallbackUserId) {
  if (fallbackUserId) {
    return fallbackUserId;
  }
  ...
}
// 修复后
function resolveCurrentUserId(fallbackUserId) {
  if (fallbackUserId && fallbackUserId !== "current" && fallbackUserId !== "self") {
    return fallbackUserId;
  }
  ...
}
```

**`getUserProfile`、`getUserDemands`、`getUserInformation`、`getUserFavorites`** — 调用前统一解析：
```javascript
export async function getUserProfile(userId) {
  const id = resolveCurrentUserId(userId);
  if (!id) throw new Error("无法获取用户信息。请先登录后重试。");
  const response = await getUserById(id);
  ...
}
```

---

## 影响范围

| 影响 | 说明 |
|------|------|
| 评价创建 | Bug #1 导致所有评价创建均抛出异常，Bug #3 导致返回值缺少 ID |
| 需求状态 | Bug #2 导致需求 `demandStatus` 永远停留在 `IN_PROGRESS` |
| 订单状态流转 | Bug #4 导致双方评价后订单永远停在 `PENDING_REVIEW`，无法到 `COMPLETED` |
| 纠纷状态流转 | Bug #5 导致创建纠纷后订单不进入 `IN_DISPUTE`，且 Service 跨边界直接操作 Order |
| 内容计数 | Bug #6 导致需求评论计数读取丢失、每次保存清零 |
| 乐观锁 | Bug #7 导致 DisputeVote 的 version 字段未写入数据库 |
| 点赞收藏状态 | Bug #8 导致列表/详情缺少当前用户 `liked`/`favorited` 标记，刷新后状态丢失 |
| 个人空间 | Bug #9 导致已登录用户访问个人空间 `/api/users/current` 500 错误 |
| 全链路流程 | 全部 7 个 Bug 叠加，核心业务流程不同程度受阻 |
| 发现方式 | Bug #1-#5 由集成测试暴露，Bug #6-#9 由代码审查+联调测试发现 |

## 状态机完整流转（修复后）

```
正常完成：
  createOrder → IN_PROGRESS → confirmComplete×2 → PENDING_REVIEW → confirmReview×2 → COMPLETED
  修复点：Bug #1 #2 #3 #4

取消：
  createOrder → IN_PROGRESS → confirmCancel×2 → CANCELED → Demand 恢复 OPEN
  修复点：Bug #2（取消后 demand 状态恢复）

纠纷：
  createOrder → IN_PROGRESS → createDispute → IN_DISPUTE
  修复点：Bug #5

审批接单：
  publishDemand(isNeedAgree=true) → applyOrder → approveOrderRequest → IN_PROGRESS
  修复点：无 Bug，该流程本身正确
```
