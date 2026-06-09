# Order模块指导文档

> 通用错误码说明：
> - Token 鉴权错误码详见 [User模块指导文档](./User模块指导文档.md#token-鉴权)，范围 40100~40103，所有需要登录态的接口均适用。
> - 用户状态错误码详见 [User模块指导文档](./User模块指导文档.md#用户状态)，范围 40110~40112。
> - 内容状态错误码详见 [Content模块指导文档](./Content模块指导文档.md#内容状态)，范围 40200~40202。

## 订单业务具体说明

（下面具体描述了订单业务，可能与之前的设计文档存在差异，可能需要对Order类进行补充）
基于需求方发布的需求，需求方可以设置是否需要接单请求，若不需要接单请求，则协助方不需要发布请求，点击接单后直接创建订单。
若需要接单请求，则协助方需要先发布接单请求，（发布请求后系统发送通知）需求方在接单请求列表中同意某个请求后才创建订单。（同意请求后系统发送通知）
订单创建后，订单状态进入IN_PROGRESS状态，订单双方可以在订单详情页看到订单信息，并可以选择完成订单。
订单经过双方都确认完成后，订单状态进入COMPLETED状态。
（这一部分也应该加一个订单完成标记，初始化为00，需求方完成时更新为01，协助方完成时更新为10，如果完成标记变为11则订单进入COMPLETED状态）

如果某一方在IN_PROGRESS状态时选择取消订单，则前端给出提示，需要另一方确认后订单状态进入CANCELLED状态，同时另一方也收到订单取消请求。
只有当双方都同意取消后订单才真正进入CANCELLED状态，如果有一方拒绝取消，则订单继续保持IN_PROGRESS状态。
（这一部分需要对Order类进行补充，增加一个取消标记初始化为00，需求方取消时更新为01，协助方取消时更新为10，如果取消标记变为11则订单进入CANCELLED状态）
（具体实现可以按你的具体想法来）

（当标记状态发生变化时，应当向另一方发送通知，提示订单状态发生变化，并需要确认；当状态彻底更改时，同时向双方发送通知）
（每当状态发生流转时，都应该向对应方发送对应通知）
（这一部分是事件驱动，为P2优先级，可以不用先实现，但最好留出扩展空间）

（注意：某一方选择取消订单，不能再选择完成订单，反之亦然）

如果任意一方在IN_PROGRESS状态选择发起Dispute，则订单直接进入CANCELLED状态，双方都无法再操作订单。（系统发送通知告知双方订单被取消，并且进入裁定流程）

## 订单状态

所有涉及查询订单信息的业务操作均可能因订单的状态抛出以下错误，各业务接口不再重复列出：

| HTTP状态码 | code  | message     | 说明          | 异常抛出位置            | 枚举名                  |
|---------|-------|------------|-------------|-------------------|------------------------|
| 400     | 40300 | 订单不存在     | 目标订单不存在     | Domain Order Service | `ORDER_NOT_FOUND`      |
| 400     | 40301 | 无权进行该操作   | 当前用户无权限操作该订单 | Domain Order Service | `ORDER_ACCESS_DENIED`  |

## Order Request Service

### 发起接单请求（POST /api/order-requests）

- 流程说明：

1. 用户行为：用户在已登录状态下，在需求详情页点击接单按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将需求标识发送到后端的发起接单请求接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析接单信息。
    - Application Service：调用 Domain Order Service 进行发起接单请求逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的需求信息和用户信息（通过 JPA），校验需求状态允许接单且非自己发布的需求，创建接单请求记录，保存到数据库。
    - Repository：与数据库交互，保存接单请求，将 JPA 保存结果返回给 Domain Order Service。
    - Domain Order Service：将接单请求结果返回给 Application Service。
    - Application Service：将接单请求结果返回给 Controller。
    - Controller：将接单请求结果返回给前端。
4. 前端处理：前端根据返回结果提示接单请求已提交或显示错误消息。

- 异常处理说明：
  E1：如果需求已经被关闭或已经过期，抛出状态错误说明
  E2：如果用户尝试对自己发布的需求发起接单请求，抛出用户状态错误说明
  E3：如果需求已达到接单上限，抛出内容状态错误说明

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40111,40112,40300,40301

| HTTP状态码 | code  | message | 说明   | 异常抛出位置 | 枚举名 |
|---------|-------|---------|------|--------|------|
| 200     | 20000 | 请求已提交  | 接单请求已成功提交 |        |      |
| 400     | 40310 | 需求已关闭    | 无法对已关闭的需求发起接单请求 | Domain Order Service | `DEMAND_CLOSED` |
| 400     | 40311 | 需求已达到接单上限  | 无法对已达到接单上限的需求发起接单请求 | Domain Order Service | `DEMAND_ORDER_LIMIT_REACHED` |
| 400     | 40312 | 无法对自己的需求发起接单请求 | 用户状态错误说明 | Domain Order Service | `CANNOT_REQUEST_OWN_DEMAND` |

### 查看需求的接单请求列表（GET /api/demands/{demandId}/order-requests）

- 流程说明：

1. 用户行为：需求方在已登录状态下，在需求详情页查看有哪些用户发起了接单请求。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的查看接单请求列表接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析需求标识。
    - Application Service：调用 Domain Order Service 进行查看接单请求列表逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的接单请求列表（通过 JPA），将请求列表返回给 Application Service。
    - Repository：与数据库交互，查询接单请求列表，将 JPA 查询结果返回给 Domain Order Service。
    - Domain Order Service：将请求列表返回给 Application Service。
    - Application Service：将请求列表返回给 Controller。
    - Controller：将请求列表返回给前端。
4. 前端处理：前端根据返回的接单请求列表更新需求详情页的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301

| HTTP状态码 | code  | message | 说明       | 异常抛出位置 | 枚举名 |
|---------|-------|---------|----------|--------|------|
| 200     | 20000 | 获取成功    | 成功获取接单请求列表 |        |      |

### 同意接单请求并创建订单（POST /api/order-requests/{requestId}/approve）

- 流程说明：

1. 用户行为：需求方在已登录状态下，在接单请求列表中选择一个接单请求，点击同意按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将接单请求标识发送到后端的同意接单请求接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析接单请求标识。
    - Application Service：调用 Domain Order Service 进行同意接单逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的接单请求信息（通过 JPA），校验请求状态允许同意且当前用户为需求方，创建订单，更新相关状态，保存到数据库。
    - Repository：与数据库交互，保存订单与状态更新，将 JPA 保存结果返回给 Domain Order Service。
    - Domain Order Service：将创建订单结果返回给 Application Service。
    - Application Service：将创建订单结果返回给 Controller。
    - Controller：将创建订单结果返回给前端。
4. 前端处理：前端根据返回结果提示订单已创建或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40111,40112,40300,40301

| HTTP状态码 | code  | message | 说明    | 异常抛出位置 | 枚举名 |
|---------|-------|---------|-------|--------|------|
| 200     | 20000 | 订单已创建  | 订单创建成功 |        |      |
| 400     | 40353 | 请求已撤销   | 无法同意已撤销的接单请求 | Domain Order Service | `REQUEST_ALREADY_CANCELLED` |

### 拒绝接单请求（POST /api/order-requests/{requestId}/reject）

- 流程说明：

1. 用户行为：需求方在已登录状态下，在接单请求列表中选择一个接单请求，点击拒绝按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将接单请求标识发送到后端的拒绝接单请求接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析接单请求标识。
    - Application Service：调用 Domain Order Service 进行拒绝接单逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的接单请求信息（通过 JPA），校验请求状态允许拒绝且当前用户为需求方，更新请求状态为已拒绝，保存到数据库。
    - Repository：与数据库交互，保存状态更新，将 JPA 保存结果返回给 Domain Order Service。
    - Domain Order Service：将拒绝结果返回给 Application Service。
    - Application Service：将拒绝结果返回给 Controller。
    - Controller：将拒绝结果返回给前端。
4. 前端处理：前端根据返回结果提示已拒绝该接单请求或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301

| HTTP状态码 | code  | message | 说明    | 异常抛出位置 | 枚举名 |
|---------|-------|---------|-------|--------|------|
| 200     | 20000 | 已拒绝    | 接单请求已拒绝 |        |      |

### 撤回接单请求（POST /api/order-requests/{requestId}/cancel）

- 流程说明：

1. 用户行为：协助方在已登录状态下，在已发起的接单请求中点击撤回按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将接单请求标识发送到后端的撤回接单请求接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析接单请求标识。
    - Application Service：调用 Domain Order Service 进行撤回接单请求逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的接单请求信息（通过 JPA），校验请求状态允许撤回且当前用户为发起者，更新请求状态为已撤回，保存到数据库。
    - Repository：与数据库交互，保存状态更新，将 JPA 保存结果返回给 Domain Order Service。
    - Domain Order Service：将撤回结果返回给 Application Service。
    - Application Service：将撤回结果返回给 Controller。
    - Controller：将撤回结果返回给前端。
4. 前端处理：前端根据返回结果提示接单请求已撤回或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301

| HTTP状态码 | code  | message | 说明      | 异常抛出位置 | 枚举名                        |
|---------|-------|---------|---------|--------|----------------------------|
| 200     | 20000 | 已撤回    | 接单请求已撤回  |        |                            |
| 400     | 40354 | 请求已处理   | 无法撤回已同意或已拒绝的接单请求 | Domain Order Service | `REQUEST_ALREADY_ACCEPTED` |

## Order Service

### 获取订单详情（GET /api/orders/{orderId}）

- 流程说明：

1. 用户行为：用户（需求方或协助方）在已登录状态下，在订单列表页面点击某条订单，进入订单详情页面。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的获取订单详情接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析订单标识。
    - Application Service：调用 Domain Order Service 进行获取订单详情逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的订单信息（通过 JPA），将订单详情返回给 Application Service。
    - Repository：与数据库交互，查询订单信息，将 JPA 查询结果返回给 Domain Order Service。
    - Domain Order Service：将订单详情返回给 Application Service。
    - Application Service：将订单详情返回给 Controller。
    - Controller：将订单详情返回给前端。
4. 前端处理：前端根据返回的订单详情更新订单详情页面的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301

| HTTP状态码 | code  | message | 说明     | 异常抛出位置 | 枚举名 |
|---------|-------|---------|--------|--------|------|
| 200     | 20000 | 获取成功    | 成功获取订单详情 |        |      |

### 完成订单（PUT /api/orders/{orderId}/complete）

- 流程说明：

1. 用户行为：需求方在已登录状态下，在订单详情页点击完成订单按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的完成订单接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析订单标识。
    - Application Service：调用 Domain Order Service 进行完成订单逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的订单信息（通过 JPA），校验订单状态允许完成且当前用户为需求方，更新订单状态为已完成，保存到数据库。
    - Repository：与数据库交互，保存订单状态更新，将 JPA 保存结果返回给 Domain Order Service。
    - Domain Order Service：将完成结果返回给 Application Service。
    - Application Service：将完成结果返回给 Controller。
    - Controller：将完成结果返回给前端。
4. 前端处理：前端根据返回结果提示订单已完成或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301

| HTTP状态码 | code  | message | 说明     | 异常抛出位置 | 枚举名 |
|---------|-------|---------|--------|--------|------|
| 200     | 20000 | 已完成    | 订单已完成   |        |      |
| 400     | 40355 | 不能同时选择完成和取消 | 订单状态冲突   | Domain Order Service | `ORDER_STATUS_CONFLICT` |

### 取消订单（PUT /api/orders/{orderId}/cancel）

- 流程说明：

1. 用户行为：需求方或协助方在已登录状态下，在订单详情页点击取消订单按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的取消订单接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析订单标识。
    - Application Service：调用 Domain Order Service 进行取消订单逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的订单信息（通过 JPA），校验订单状态允许取消且当前用户为参与方，更新订单状态为已取消，保存到数据库。
    - Repository：与数据库交互，保存订单状态更新，将 JPA 保存结果返回给 Domain Order Service。
    - Domain Order Service：将取消结果返回给 Application Service。
    - Application Service：将取消结果返回给 Controller。
    - Controller：将取消结果返回给前端。
4. 前端处理：前端根据返回结果提示订单已取消或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301

| HTTP状态码 | code  | message | 说明     | 异常抛出位置 | 枚举名 |
|---------|-------|---------|--------|--------|------|
| 200     | 20000 | 已取消    | 订单已取消   |        |      |
| 400     | 40356 | 不能同时选择完成和取消 | 订单状态冲突   | Domain Order Service | `ORDER_STATUS_CONFLICT` |

### 获取我的订单列表（GET /api/orders/me）

- 流程说明：

1. 用户行为：用户在已登录状态下，在订单管理页面查看我的订单列表。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的获取我的订单列表接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token。
    - Application Service：调用 Domain Order Service 进行获取订单列表逻辑处理。
    - Domain Order Service：通过 Repository 接口查询数据库中的订单列表（通过 JPA），将订单列表返回给 Application Service。
    - Repository：与数据库交互，查询订单列表，将 JPA 查询结果返回给 Domain Order Service。
    - Domain Order Service：将订单列表返回给 Application Service。
    - Application Service：将订单列表返回给 Controller。
    - Controller：将订单列表返回给前端。
4. 前端处理：前端根据返回的订单列表更新订单管理页面的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message | 说明       | 异常抛出位置 | 枚举名 |
|---------|-------|---------|----------|--------|------|
| 200     | 20000 | 获取成功    | 成功获取订单列表  |        |      |

## 互评业务具体说明

当订单进入COMPLETED状态后，订单双方可以在订单页看到互评按钮，点击后可以发表互评信息
互评刚开始仅自己可见，只有双方都发表了互评信息后，互评信息才会对双方可见
关于互评信息的更新与删除，只有订单双方还未都发表互评信息时才允许操作，一旦双方都发表了互评信息后，互评信息就不允许再修改或删除了，同时还有时间限制（订单完成后12h内）
（这个部分依旧可以用状态标记来实现，增加一个互评标记，初始化为00，需求方互评时更新为01，协助方互评时更新为10，如果互评标记变为11则互评信息对双方可见）
（每当状态标记发生变化时，应当向另一方发送通知，提示互评状态发生变化，并需要确认；当状态彻底更改时，同时向双方发送通知）（依旧P2优先级）

## 评价状态

所有涉及查询评价信息的业务操作均可能因评价的状态抛出以下错误，各业务接口不再重复列出：

| HTTP状态码 | code  | message     | 说明          | 异常抛出位置             | 枚举名                   |
|---------|-------|------------|-------------|--------------------|-------------------------|
| 400     | 40400 | 评价不存在     | 目标评价不存在     | Domain Review Service  | `REVIEW_NOT_FOUND`      |
| 400     | 40401 | 无权进行该操作   | 当前用户无权限操作该评价 | Domain Review Service  | `REVIEW_ACCESS_DENIED`  |
| 400     | 40402 | 评价已被删除    | 目标评价已被删除    | Domain Review Service  | `REVIEW_DELETED`        |

## 互评接口

### 提交评价（POST /api/reviews）

- 流程说明：

1. 用户行为：订单完成后，用户在订单详情页点击评价按钮，输入评分（1-5）和评价内容，点击提交。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将评价信息发送到后端的提交评价接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析评价信息。
    - Application Service：调用 Domain Review Service 进行提交评价逻辑处理。
    - Domain Review Service：通过 Repository 接口查询数据库中的订单信息（通过 JPA），校验订单已完成且未被评价，创建评价记录，保存到数据库。
    - Repository：与数据库交互，保存评价，将 JPA 保存结果返回给 Domain Review Service。
    - Domain Review Service：将提交结果返回给 Application Service。
    - Application Service：将提交结果返回给 Controller。
    - Controller：将提交结果返回给前端。
4. 前端处理：前端根据返回结果提示评价已提交或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301,40400,40401,40402

| HTTP状态码 | code  | message           | 说明            | 异常抛出位置             | 枚举名                       |
|---------|-------|------------------|---------------|--------------------|-----------------------------|
| 200     | 20000 | 评价提交成功         | 评价已成功提交       |                    |                             |
| 400     | 40450 | 订单未完成，无法评价     | 订单尚未进入已完成状态   | Domain Review Service | `ORDER_NOT_COMPLETED`       |
| 400     | 40451 | 订单已评价，无法重复评价   | 当前用户已对订单发表过评价 | Domain Review Service | `ORDER_ALREADY_EVALUATED`   |
| 400     | 40452 | 评价内容不能为空       | 评价文字内容为空      | Application Service   | `REVIEW_CONTENT_BLANK`      |
| 400     | 40453 | 评价内容长度不能超过500字符 | 评价文字超出长度限制    | Application Service   | `REVIEW_CONTENT_TOO_LONG`   |
| 400     | 40454 | 评分必须在1到5之间      | 评分超出有效范围      | Application Service   | `REVIEW_RATING_OUT_OF_RANGE` |

### 更新评价（PUT /api/reviews/{reviewId}）

- 流程说明：

1. 用户行为：用户在已登录状态下，在评价管理页面修改自己已发表的评价。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将修改后的评价信息发送到后端的更新评价接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析评价标识和请求体中解析更新内容。
    - Application Service：调用 Domain Review Service 进行更新评价逻辑处理。
    - Domain Review Service：通过 Repository 接口查询数据库中的评价信息（通过 JPA），校验评价允许修改，更新评价内容，保存到数据库。
    - Repository：与数据库交互，保存评价更新，将 JPA 保存结果返回给 Domain Review Service。
    - Domain Review Service：将更新结果返回给 Application Service。
    - Application Service：将更新结果返回给 Controller。
    - Controller：将更新结果返回给前端。
4. 前端处理：前端根据返回结果提示评价已更新或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40400,40401,40402

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置             | 枚举名                    |
|---------|-------|------------|-----------|--------------------|--------------------------|
| 200     | 20000 | 评价更新成功    | 评价已更新成功   |                    |                          |
| 400     | 40450 | 订单未完成，无法评价 | 订单尚未进入已完成状态 | Domain Review Service | `ORDER_NOT_COMPLETED`    |
| 400     | 40455 | 评价无法修改     | 双方已互评，评价不可修改 | Domain Review Service | `REVIEW_CANNOT_UPDATE`   |

### 删除评价（DELETE /api/reviews/{reviewId}）

- 流程说明：

1. 用户行为：用户在已登录状态下，在评价管理页面删除自己已发表的评价。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的删除评价接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析评价标识。
    - Application Service：调用 Domain Review Service 进行删除评价逻辑处理。
    - Domain Review Service：通过 Repository 接口查询数据库中的评价信息（通过 JPA），校验评价允许删除，将评价状态置为已删除，保存到数据库。
    - Repository：与数据库交互，保存评价状态更新，将 JPA 保存结果返回给 Domain Review Service。
    - Domain Review Service：将删除结果返回给 Application Service。
    - Application Service：将删除结果返回给 Controller。
    - Controller：将删除结果返回给前端。
4. 前端处理：前端根据返回结果提示评价已删除或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40400,40401,40402

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置             | 枚举名                    |
|---------|-------|------------|-----------|--------------------|--------------------------|
| 200     | 20000 | 评价删除成功    | 评价已删除成功   |                    |                          |
| 400     | 40450 | 订单未完成，无法评价 | 订单尚未进入已完成状态 | Domain Review Service | `ORDER_NOT_COMPLETED`    |
| 400     | 40456 | 评价无法删除     | 双方已互评，评价不可删除 | Domain Review Service | `REVIEW_CANNOT_DELETE`   |

### 获取订单的双方评价（GET /api/orders/{orderId}/reviews）

- 流程说明：

1. 用户行为：用户在已登录状态下，在订单详情页查看订单双方的评价。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的获取评价接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析订单标识。
    - Application Service：调用 Domain Review Service 进行获取评价逻辑处理。
    - Domain Review Service：通过 Repository 接口查询数据库中的评价信息（通过 JPA），将评价结果返回给 Application Service。
    - Repository：与数据库交互，查询评价信息，将 JPA 查询结果返回给 Domain Review Service。
    - Domain Review Service：将评价结果返回给 Application Service。
    - Application Service：将评价结果返回给 Controller。
    - Controller：将评价结果返回给前端。
4. 前端处理：前端根据返回的评价信息更新订单详情页的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40300,40301,40400,40401,40402

| HTTP状态码 | code  | message | 说明     | 异常抛出位置 | 枚举名 |
|---------|-------|---------|--------|--------|------|
| 200     | 20000 | 获取成功    | 成功获取评价信息 |        |      | 