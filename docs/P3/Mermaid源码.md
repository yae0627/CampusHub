# Mermaid 源码

> 本文档包含 CampusHub 项目所有核心图表的 Mermaid 源码及对应渲染图。
> 基于实际源代码（`backend/src/main/java/com/campushub/campusbackend/domain/`）生成，确保与代码一致。

---

## 目录

1. [领域类图](#一领域类图)
2. [订单状态机](#二订单状态机-order)
3. [需求状态机](#三需求状态机-demandcontent)
4. [纠纷状态机](#四纠纷状态机-dispute)
5. [接单请求状态机](#五接单请求状态机-orderrequest)
6. [领域事件序列图](#六领域事件序列图)
7. [DDD 分层架构图](#七ddd-分层架构图)

---

## 一、领域类图

### Mermaid 源码

```mermaid
classDiagram
    direction TB

    %% ==================== User 域 ====================
    class User {
        -Long userId
        -String passwordHash
        -String nickname
        -Campus campus
        -String studentId
        -String email
        -String avatarUrl
        -LocalDateTime registrationDate
        -LocalDateTime lastLoginDate
        -LocalDateTime updatedDate
        -Identity identity
        -UserStatus status
        +updateProfile(nickname, campus, email) void
        +changePassword(newPasswordHash) void
        +recordLogin(loginTime) void
        +deactivateAccount() void
        +changeIdentity(newIdentity) void
        +changeStatus(newStatus) void
        +canLogin() boolean
        +canPublishContent() boolean
        +canAcceptOrder() boolean
        +canComment() boolean
    }

    class Favorite {
        -Long favoriteId
        -Long userId
        -Long contentId
        -ContentType contentType
        -LocalDateTime createdDate
        +create(userId, contentId, contentType)$ Favorite
    }

    %% ==================== Content 域 ====================
    class Content {
        <<abstract>>
        -Long contentId
        -ContentType contentType
        -Long authorId
        -String title
        -String description
        -List~Long~ imageIds
        -Long viewCount
        -Long favoriteCount
        -Long commentCount
        -ContentStatus status
        -LocalDateTime createdDate
        -LocalDateTime updatedDate
        +increaseFavoriteCount() void
        +decreaseFavoriteCount() void
        +incrementViewCount() void
        +incrementCommentCount() void
        +decrementCommentCount() void
    }

    class DemandContent {
        -Campus campus
        -String location
        -BigDecimal reward
        -LocalDateTime deadline
        -Boolean isNeedAgree
        -DemandStatus demandStatus
        -Long version
        -List~DemandTag~ demandTags
    }

    class InformationContent {
        -Long likeCount
        -List~InformationTag~ informationTags
        +incrementLikeCount() void
        +decrementLikeCount() void
    }

    class Comment {
        -Long commentId
        -CommentTargetType targetType
        -Long targetId
        -Long authorId
        -Long parentCommentId
        -String text
        -Long likeCount
        -CommentStatus status
        -LocalDateTime createdDate
        -LocalDateTime updatedDate
        +create(targetType, targetId, authorId, parentCommentId, text)$ Comment
        +like() void
        +unlike() void
        +markDeleted() void
    }

    %% ==================== Order 域 ====================
    class OrderRequest {
        -Long requestId
        -Long demandId
        -Long clientId
        -Long providerId
        -String requestMessage
        -OrderRequestStatus status
        -LocalDateTime createdDate
        -LocalDateTime actedDate
        -Long version
        +createRequest(demandId, clientId, providerId, requestMessage)$ OrderRequest
        +approve() void
        +reject() void
        +cancel() void
        +isPending() boolean
        +canBeActedBy(operatorId) boolean
    }

    class Order {
        -Long orderId
        -Long demandId
        -Long clientId
        -Long providerId
        -BigDecimal reward
        -OrderStatus status
        -int completeFlag
        -int cancelFlag
        -int pendingReviewFlag
        -LocalDateTime createdDate
        -LocalDateTime acceptedDate
        -LocalDateTime completedDate
        -LocalDateTime canceledDate
        -Long version
        +createOrder(demandId, clientId, reward)$ Order
        +acceptOrder(providerId) void
        +confirmComplete(operatorId) void
        +confirmReview(operatorId) void
        +confirmCancel(operatorId) void
        +markDisputed() void
        +canAccept() boolean
        +canComplete() boolean
        +canCancel() boolean
        +isOrderParty(userId) boolean
        +hasConfirmedComplete(operatorId) boolean
        +hasConfirmedCancel(operatorId) boolean
    }

    %% ==================== Review 域 ====================
    class Review {
        -Long reviewId
        -Long orderId
        -Long fromUserId
        -Long toUserId
        -BigDecimal rating
        -String comment
        -ReviewStatus status
        -LocalDateTime createdDate
        -LocalDateTime updatedDate
        -Long version
        +isValidRating(rating) boolean
        +updateReview(newRating, newComment) void
        +deleteReview() void
    }

    %% ==================== Credit 域 ====================
    class Credit {
        -Long creditId
        -Long userId
        -Double creditScore
        -CreditLevel level
        -Integer violationCount
        -LocalDateTime updatedDate
        +increaseCredit(points) void
        +decreaseCredit(points) void
        +recordViolation() void
        +updateCreditLevel() void
    }

    class CreditRecord {
        -Long recordId
        -Long userId
        -Double delta
        -CreditChangeType reason
        -Long relatedId
        -LocalDateTime createdDate
        +createRecord(userId, delta, reason, relatedId)$ CreditRecord
    }

    %% ==================== Dispute 域 ====================
    class Dispute {
        -Long disputeId
        -Long orderId
        -Long complainantId
        -Long respondentId
        -String reason
        -String resolution
        -AdjudicateDecision decision
        -String adjudicateReason
        -DisputeStatus status
        -List~Long~ images
        -int supportingCount
        -int opposingCount
        -Long version
        -LocalDateTime createdDate
        -LocalDateTime resolvedDate
        +supportDispute() void
        +opposeDispute() void
        +revokeSupport() void
        +revokeOppose() void
        +adjudicate(decision, reason) void
        +startProcessing() void
        +autoTransitionToProcessing() void
        +autoResolve() void
        +isOpen() boolean
        +isExpiredOpen() boolean
        +isExpiredProcessing() boolean
        +needsAutoTransition() boolean
        +isParty(userId) boolean
    }

    class DisputeVote {
        -Long voteId
        -Long disputeId
        -Long voterId
        -VoteType voteType
        -LocalDateTime createdDate
        -Long version
        +updateVoteType(newVoteType) void
    }

    %% ==================== Report 域 ====================
    class Report {
        -Long reportId
        -Long reporterId
        -ReportTargetType targetType
        -Long targetId
        -String reason
        -List~Long~ images
        -ReportStatus status
        -AdjudicateDecision decision
        -String adjudicateReason
        -Long handlerId
        -LocalDateTime createdDate
        -LocalDateTime handledDate
        +createReport(reporterId, targetType, targetId, reason, images)$ Report
        +adjudicate(decision, reason, handlerId) void
    }

    %% ==================== Communication 域 ====================
    class Message {
        -Long messageId
        -Long conversationId
        -Long senderId
        -Long receiverId
        -String content
        -MessageType type
        -boolean isRead
        -boolean isRecalled
        -boolean isDeletedBySender
        -boolean isDeletedByReceiver
        -LocalDateTime sendTime
        -LocalDateTime createdDate
        +create(conversationId, senderId, receiverId, content)$ Message
        +markAsRead() void
        +recall() void
        +deleteBySender() void
        +deleteByReceiver() void
        +isVisibleTo(userId) boolean
    }

    class Conversation {
        -Long conversationId
        -Long userId1
        -Long userId2
        -Long lastMessageId
        -LocalDateTime lastMessageTime
        -LocalDateTime createdDate
        -LocalDateTime updatedDate
        +create(userA, userB)$ Conversation
        +hasParticipant(userId) boolean
        +getOtherParticipantId(currentUserId) Long
    }

    class Notification {
        -Long notificationId
        -Long recipientId
        -MessageType type
        -String title
        -String content
        -boolean isRead
        -Long relatedId
        -LocalDateTime createdDate
        +create(recipientId, type, title, content, relatedId)$ Notification
        +markAsRead() void
    }

    %% ==================== Image 域 ====================
    class Image {
        -Long imageId
        -Long uploaderId
        -String url
        -String name
        -Long size
        -String mimeType
        -String description
        -LocalDateTime uploadedDate
        +uploadImage(uploaderId, url, name, size, mimeType, description)$ Image
        +isValidImageType() boolean
        +getFileSizeInMB() Double
    }

    %% ==================== AuthService ====================
    class AuthService {
        +register(userId, rawPassword, studentId, nickname, campus, email) User
        +login(userId, rawPassword) LoginResult
        +logout(userId, token) void
        +validatePassword(rawPassword, passwordHash) boolean
        +encodePassword(rawPassword) String
        +generateToken(user) String
        +invalidateToken(token) void
    }

    %% ==================== 枚举 ====================
    class Campus {
        <<enumeration>>
        GULOU
        PUKOU
        XIANLIN
        SUZHOU
    }
    class Identity {
        <<enumeration>>
        REGULAR
        HIGH_CREDIT
        ADMIN
    }
    class UserStatus {
        <<enumeration>>
        NORMAL
        BANNED
        LOCKED
        DEACTIVATED
    }
    class ContentType {
        <<enumeration>>
        DEMAND
        INFORMATION
    }
    class ContentStatus {
        <<enumeration>>
        DRAFT
        PUBLISHED
        DELETED
    }
    class DemandStatus {
        <<enumeration>>
        OPEN
        IN_PROGRESS
        COMPLETED
        CANCELED
        EXPIRED
    }
    class OrderRequestStatus {
        <<enumeration>>
        PENDING
        APPROVED
        REJECTED
        CANCELED
    }
    class OrderStatus {
        <<enumeration>>
        IN_PROGRESS
        PENDING_REVIEW
        COMPLETED
        CANCELED
        IN_DISPUTE
    }
    class ReviewStatus {
        <<enumeration>>
        ACTIVE
        DELETED
    }
    class CreditLevel {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
    }
    class DisputeStatus {
        <<enumeration>>
        OPEN
        PROCESSING
        RESOLVED
        REJECTED
    }
    class ReportStatus {
        <<enumeration>>
        PENDING
        APPROVED
        DISMISSED
    }
    class MessageType {
        <<enumeration>>
        TEXT
        ORDER_NOTIFICATION
        REVIEW_NOTIFICATION
        DISPUTE_NOTIFICATION
        SYSTEM_NOTIFICATION
    }

    %% ==================== 继承关系 ====================
    Content <|-- DemandContent : extends
    Content <|-- InformationContent : extends

    %% ==================== User 关联 ====================
    User "1" --> "*" Content : author
    User "1" --> "*" Comment : author
    User "1" --> "*" Favorite : user
    User "1" --> "*" OrderRequest : client / provider
    User "1" --> "*" Order : client / provider
    User "1" --> "*" Review : from / to
    User "1" --> "1" Credit : userId
    User "1" --> "*" CreditRecord : userId
    User "1" --> "*" Dispute : complainant / respondent
    User "1" --> "*" DisputeVote : voter
    User "1" --> "*" Report : reporter / handler
    User "1" --> "*" Message : sender / receiver
    User "1" --> "*" Conversation : participant
    User "1" --> "*" Notification : recipient
    User "1" --> "*" Image : uploader

    %% ==================== Content 关联 ====================
    Content "1" --> "*" Favorite : contentId
    Content "1" --> "*" Comment : target (CONTENT)
    Content "1" --> "*" Image : imageIds

    %% ==================== DemandContent 关联 ====================
    DemandContent "1" --> "*" OrderRequest : demandId
    DemandContent "1" --> "0..1" Order : demandId

    %% ==================== Comment 自引用 ====================
    Comment "1" --> "*" Comment : parentCommentId

    %% ==================== Order 关联 ====================
    OrderRequest "1" --> "0..1" Order : 同意后生成
    Order "1" --> "*" Review : orderId
    Order "1" --> "0..1" Dispute : orderId

    %% ==================== Dispute 关联 ====================
    Dispute "1" --> "*" Comment : target (DISPUTE)
    Dispute "1" --> "*" DisputeVote : disputeId
    Dispute "1" --> "*" Image : images

    %% ==================== Report 关联 ====================
    Report "1" --> "*" Image : images

    %% ==================== Communication 关联 ====================
    Conversation "1" --> "*" Message : conversationId

    %% ==================== Credit 关联 ====================
    Credit "1" --> "*" CreditRecord : userId
```

### 关系说明

| 关系 | 说明 |
|---|---|
| `User 1 ── * Content` | 一个用户可发布多条内容 |
| `User 1 ── 1 Credit` | 一个用户对应一个信用账户 |
| `Content 1 ── * Comment` | 一条内容可有多条评论 |
| `Content <|-- DemandContent` | 需求内容继承自抽象内容基类 |
| `Content <|-- InformationContent` | 资讯内容继承自抽象内容基类 |
| `DemandContent 1 ── 0..1 Order` | 一个需求最多有一个有效订单 |
| `DemandContent 1 ── * OrderRequest` | 一个需求可收到多个接单请求 |
| `Order 1 ── * Review` | 一个订单有双方评价 |
| `Order 1 ── 0..1 Dispute` | 一个订单可有零或一个纠纷 |
| `Dispute 1 ── * DisputeVote` | 一个纠纷可有多人投票 |
| `Conversation 1 ── * Message` | 一个会话包含多条消息 |
| `Comment 1 ── * Comment` | 评论支持多级回复（自引用） |

---

## 二、订单状态机 (Order)

### Mermaid 源码

```mermaid
stateDiagram-v2
    direction LR

    [*] --> IN_PROGRESS : 创建订单 / 接单

    IN_PROGRESS --> PENDING_REVIEW : 双方确认完成<br/>(confirmComplete ×2)
    IN_PROGRESS --> CANCELED : 双方确认取消<br/>(confirmCancel ×2)
    IN_PROGRESS --> IN_DISPUTE : 进入纠纷<br/>(markDisputed)

    PENDING_REVIEW --> COMPLETED : 双方互评<br/>(confirmReview ×2)
    PENDING_REVIEW --> IN_DISPUTE : 进入纠纷<br/>(markDisputed)

    COMPLETED --> [*] : 正常结束
    COMPLETED --> IN_DISPUTE : 进入纠纷<br/>(markDisputed)

    CANCELED --> [*] : 正常结束
    CANCELED --> IN_DISPUTE : 进入纠纷<br/>(markDisputed)

    IN_DISPUTE --> [*] : 纠纷结束<br/>(管理员裁定)

    note right of IN_PROGRESS
        初始状态
        completeFlag = 0
        cancelFlag = 0
        pendingReviewFlag = 0
    end note

    note right of PENDING_REVIEW
        双方确认完成后自动进入
        等待双方互评
    end note
```

### 订单完成/取消确认标记（位标志）

| 标记位 | 值 | 含义 |
|---|---|---|
| `COMPLETE_CLIENT` | 1 (bit 0) | 需求方已确认完成 |
| `COMPLETE_PROVIDER` | 2 (bit 1) | 协助方已确认完成 |
| `COMPLETE_BOTH` | 3 (1\|2) | 双方均已确认完成 → 进入 PENDING_REVIEW |
| `CANCEL_CLIENT` | 1 (bit 0) | 需求方已申请取消 |
| `CANCEL_PROVIDER` | 2 (bit 1) | 协助方已申请取消 |
| `CANCEL_BOTH` | 3 (1\|2) | 双方均已申请取消 → 进入 CANCELED |
| `PENDING_REVIEW_CLIENT` | 1 (bit 0) | 需求方已评价 |
| `PENDING_REVIEW_PROVIDER` | 2 (bit 1) | 协助方已评价 |
| `PENDING_REVIEW_BOTH` | 3 (1\|2) | 双方均已评价 → 进入 COMPLETED |

---

## 三、需求状态机 (DemandContent)

### Mermaid 源码

```mermaid
stateDiagram-v2
    direction LR

    [*] --> OPEN : 发布需求

    OPEN --> IN_PROGRESS : 有人接单且订单开始
    OPEN --> CANCELED : 发布者取消
    OPEN --> EXPIRED : 超过截止时间

    IN_PROGRESS --> COMPLETED : 订单完成
    IN_PROGRESS --> CANCELED : 订单取消

    COMPLETED --> [*]
    CANCELED --> [*]
    EXPIRED --> [*]

    note left of OPEN
        初始状态
        可被接单
    end note

    note left of EXPIRED
        超过 deadline
        仍可被编辑后重新发布
    end note
```

---

## 四、纠纷状态机 (Dispute)

### Mermaid 源码

```mermaid
stateDiagram-v2
    direction LR

    [*] --> OPEN : 发起纠纷投诉

    OPEN --> PROCESSING : 管理员开始处理<br/>(startProcessing)
    OPEN --> PROCESSING : 超时自动转入<br/>(autoTransition, 7天)
    OPEN --> RESOLVED : 管理员裁定执行<br/>(adjudicate EXECUTE)
    OPEN --> REJECTED : 管理员裁定驳回<br/>(adjudicate REJECT)

    PROCESSING --> RESOLVED : 管理员裁定执行<br/>(adjudicate EXECUTE)
    PROCESSING --> RESOLVED : 超时自动裁定<br/>(autoResolve, +3天)

    RESOLVED --> [*]
    REJECTED --> [*]

    note right of OPEN
        投票阶段
        - 高信用用户可投票
        - 当事人不可投票
    end note

    note right of PROCESSING
        管理员审核中
        OPEN 超7天自动转入
    end note
```

---

## 五、接单请求状态机 (OrderRequest)

### Mermaid 源码

```mermaid
stateDiagram-v2
    direction LR

    [*] --> PENDING : 协助方发起接单请求

    PENDING --> APPROVED : 需求方同意<br/>(approve)
    PENDING --> REJECTED : 需求方拒绝<br/>(reject)
    PENDING --> CANCELED : 协助方撤回<br/>(cancel)

    APPROVED --> [*] : 创建 Order
    REJECTED --> [*]
    CANCELED --> [*]

    note left of PENDING
        待处理状态
        仅此状态可被操作
    end note
```

---

## 六、领域事件序列图

### 订单完成触发跨域联动

```mermaid
sequenceDiagram
    actor Client as 需求方
    actor Provider as 协助方
    participant OrderSvc as OrderApplicationService
    participant Order as Order (Domain)
    participant EventPub as DomainEventPublisher
    participant CreditHandler as CreditEventHandler
    participant ReviewHandler as ReviewEventHandler
    participant NotifyHandler as NotificationListener

    Client->>OrderSvc : confirmComplete(clientId)
    OrderSvc->>Order : confirmComplete(clientId)
    Order-->>OrderSvc : completeFlag |= 1

    Provider->>OrderSvc : confirmComplete(providerId)
    OrderSvc->>Order : confirmComplete(providerId)
    Order-->>Order : completeFlag = 3 → status = PENDING_REVIEW
    Order-->>EventPub : 发布 OrderCompletedEvent

    par 并行处理
        EventPub->>CreditHandler : onOrderCompleted(event)
        CreditHandler->>CreditHandler : 计算信用加分
        CreditHandler->>CreditHandler : 写入 CreditRecord

        EventPub->>ReviewHandler : onOrderCompleted(event)
        ReviewHandler->>ReviewHandler : 发送评价提醒

        EventPub->>NotifyHandler : onOrderCompleted(event)
        NotifyHandler->>NotifyHandler : 推送系统通知<br/>(Message + Notification)
    end
```

### 纠纷裁定触发信用扣分

```mermaid
sequenceDiagram
    actor Admin as 管理员
    participant DisputeSvc as DisputeApplicationService
    participant Dispute as Dispute (Domain)
    participant EventPub as DomainEventPublisher
    participant CreditHandler as CreditEventHandler
    participant Credit as Credit (Domain)
    participant NotifyHandler as NotificationListener

    Admin->>DisputeSvc : adjudicate(EXECUTE, reason)
    DisputeSvc->>Dispute : adjudicate(EXECUTE, reason)
    Dispute-->>Dispute : status = RESOLVED
    Dispute-->>EventPub : 发布 DisputeCompletedEvent

    par 并行处理
        EventPub->>CreditHandler : onDisputeCompleted(event)
        CreditHandler->>CreditHandler : 根据策略计算扣分<br/>(DisputeLostDeductionStrategy)
        CreditHandler->>Credit : decreaseCredit(points)
        CreditHandler->>Credit : recordViolation()
        CreditHandler->>CreditHandler : 写入 CreditRecord

        EventPub->>NotifyHandler : onDisputeCompleted(event)
        NotifyHandler->>NotifyHandler : 通知双方当事人
    end
```

---

## 七、DDD 分层架构图

### Mermaid 源码

```mermaid
graph TB
    subgraph Interfaces["Interfaces 接口层"]
        direction LR
        AuthCtrl[AuthController]
        UserCtrl[UserController]
        AdminCtrl[UserAdminController]
        ContentCtrl[ContentController]
        CommentCtrl[CommentController]
        OrderCtrl[OrderController]
        OrderReqCtrl[OrderRequestController]
        ReviewCtrl[ReviewController]
        CreditCtrl[CreditController]
        DisputeCtrl[DisputeController]
        ReportCtrl[ReportController]
        ImageCtrl[ImageController]
        MsgCtrl[MessageController]
        ConvCtrl[ConversationController]
        NotifCtrl[NotificationController]
        ApiResp[ApiResponse]
        ExcHandler[GlobalExceptionHandler]
    end

    subgraph Application["Application 应用层"]
        direction TB
        subgraph AuthApp[认证]
            AuthAppSvc[AuthApplicationService]
        end
        subgraph UserApp[用户]
            UserAppSvc[UserApplicationService]
            UserAdminAppSvc[UserAdminApplicationService]
        end
        subgraph ContentApp[内容]
            ContentAppSvc[ContentApplicationService]
            CommentAppSvc[CommentApplicationService]
        end
        subgraph OrderApp[订单]
            OrderAppSvc[OrderApplicationService]
        end
        subgraph ReviewApp[评价]
            ReviewAppSvc[ReviewApplicationService]
        end
        subgraph CreditApp[信用]
            CreditAppSvc[CreditApplicationService]
            CreditUpdateAppSvc[CreditUpdateApplicationService]
        end
        subgraph DisputeApp[纠纷]
            DisputeAppSvc[DisputeApplicationService]
        end
        subgraph ReportApp[举报]
            ReportAppSvc[ReportApplicationService]
        end
        subgraph CommApp[通信]
            MsgAppSvc[MessageApplicationService]
            ConvAppSvc[ConversationApplicationService]
            NotifAppSvc[NotificationApplicationService]
            NotifEventSvc[NotificationEventService]
        end
        ImageAppSvc[ImageApplicationService]
        ViewCountSvc[ViewCountService]
    end

    subgraph Domain["Domain 领域层"]
        direction TB
        UserDomain[User 域]
        ContentDomain[Content 域]
        OrderDomain[Order 域]
        ReviewDomain[Review 域]
        CreditDomain[Credit 域]
        DisputeDomain[Dispute 域]
        ReportDomain[Report 域]
        MessageDomain[Message 域]
        ImageDomain[Image 域]
        DomainEvent[DomainEvent 领域事件]
    end

    subgraph Infrastructure["Infrastructure 基础设施层"]
        direction TB
        subgraph Persistence[持久化]
            JpaEntities[JPA Entities]
            SpringDataRepos[Spring Data Repos]
            MysqlRepos[MySQL Repos]
        end
        subgraph Security[安全]
            BCryptSvc[BCryptPasswordService]
            JwtSvc[JwtTokenService]
        end
        subgraph Event[事件]
            EventPub[DomainEventPublisher]
            EventListeners[Event Listeners]
        end
        subgraph WebSocket[WebSocket]
            WsConfig[WebSocketConfig]
            WsAuth[WebSocketAuthInterceptor]
        end
        ImageStorage[FileSystemImageStorage]
        Scheduler[DisputeAutoCloseScheduler]
        Seeding[DatabaseSeeder]
    end

    Interfaces --> Application
    Application --> Domain
    Application --> Infrastructure : 依赖倒置<br/>(通过接口)
    Domain --> Infrastructure : 依赖倒置<br/>(通过接口)
    Infrastructure --> Domain : 实现接口

    AuthAppSvc -.-> AuthService : 使用
    CreditUpdateAppSvc -.-> CreditDeductionStrategy : 策略模式
```

### 设计模式标注

| 模式 | 应用位置 | 说明 |
|---|---|---|
| **观察者 / 领域事件** | Order → Credit / Review / Message | 订单完成后发布事件，各域独立订阅处理 |
| **状态模式** | Order、DemandContent、Dispute | 状态流转规则封装，替代 if/else 分支 |
| **策略模式** | Credit 扣分计算 | 不同违规类型对应不同扣分算法 |
| **工厂方法** | Order.createOrder()、Message.create()、Comment.create() 等 | 静态工厂方法创建实体 |
| **依赖倒置** | Domain Repository 接口 ↔ Infrastructure 实现 | 领域层定义接口，基础设施层实现 |

---

## 附录：如何渲染 Mermaid 图

### 方式一：VS Code 插件
安装 `Markdown Preview Mermaid Support` 插件，直接在 VS Code 中预览。

### 方式二：在线工具
访问 [Mermaid Live Editor](https://mermaid.live/)，粘贴源码即可在线编辑和导出 PNG/SVG。

### 方式三：命令行
```bash
npm install -g @mermaid-js/mermaid-cli
mmdc -i Mermaid源码.md -o output.png
```
