# Content模块指导文档

> 通用错误码说明：
> - Token 鉴权错误码详见 [User模块指导文档](./User模块指导文档.md#token-鉴权)，范围 40100~40103，所有需要登录态的接口均适用。
> - 用户状态错误码详见 [User模块指导文档](./User模块指导文档.md#用户状态)，范围 40110~40112。

## 业务具体说明

这一部分的逻辑你应该十分熟悉了，就和发一条朋友圈或者QQ空间差不多，就连交互流程也很类似。
总之如果不知道怎么写就参考一下这些社区类的应用，不过如果有什么具体问题还是及时联系（其实我实在写不动了）

关于评论的设计，可以参考一下你刷视频的时候，一个视频，点开评论区，可以看到评论列表，每个评论还可有自己的一个子评论列表，点赞等功能。

（事件驱动的设计应当只有被回复时触发，但是依然P2优先级，预留就好）

## 内容状态

所有涉及查询内容信息的业务操作均可能因内容的状态抛出以下错误，各业务接口不再重复列出：

| HTTP状态码 | code  | message     | 说明            | 异常抛出位置              | 枚举名                   |
|---------|-------|------------|---------------|---------------------|-------------------------|
| 400     | 40200 | 内容不存在     | 目标内容不存在       | Domain Content Service | `CONTENT_NOT_FOUND`     |
| 400     | 40201 | 无权进行该操作   | 当前用户无权执行该操作   | Domain Content Service | `CONTENT_ACCESS_DENIED` |
| 400     | 40202 | 内容已被删除    | 目标内容已被删除      | Domain Content Service | `CONTENT_DELETED`       |

## Content Service

### 发布需求（POST /api/contents/demands）

- 流程说明：

1. 用户行为：用户在已登录状态下，在发布页面填写需求的标题、描述、标签、校区、地点、报酬、截止时间等信息，附带可选图片，点击发布按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将需求表单数据发送到后端的发布需求接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析需求信息。
    - Application Service：校验请求参数（标题、描述、地点、校区不能为空，报酬不能为负数，截止时间需为未来时间），调用 Domain Content Service 进行发布需求逻辑处理。
    - Domain Content Service：创建需求内容对象，设置发布者信息与内容状态，通过 Repository 接口将需求内容保存到数据库（通过 JPA）。
    - Repository：与数据库交互，保存需求内容，将 JPA 保存结果返回给 Domain Content Service。
    - Domain Content Service：将发布结果返回给 Application Service。
    - Application Service：将发布结果返回给 Controller。
    - Controller：将发布结果返回给前端。
4. 前端处理：前端根据返回结果提示发布成功或显示错误消息，成功时跳转到需求详情页。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40111,40112

| HTTP状态码 | code  | message           | 说明                | 异常抛出位置              | 枚举名                       |
|---------|-------|------------------|-------------------|---------------------|-----------------------------|
| 200     | 20000 | 发布成功            | 需求发布成功            |                     |                             |
| 400     | 40250 | 标题不能为空          | 标题字段为空            | Application Service  | `CONTENT_TITLE_BLANK`       |
| 400     | 40251 | 标题长度不能超过100字符  | 标题字段超出长度限制        | Application Service  | `CONTENT_TITLE_TOO_LONG`    |
| 400     | 40252 | 描述不能为空          | 描述字段为空            | Application Service  | `CONTENT_DESCRIPTION_BLANK` |
| 400     | 40253 | 描述长度不能超过1000字符  | 描述字段超出长度限制        | Application Service  | `CONTENT_DESCRIPTION_TOO_LONG` |
| 400     | 40260 | 位置不能为空          | 地点字段为空            | Application Service  | `DEMAND_LOCATION_BLANK`     |
| 400     | 40261 | 位置长度不能超过100字符   | 地点字段超出长度限制        | Application Service  | `DEMAND_LOCATION_TOO_LONG`  |
| 400     | 40262 | 金额不能为负数         | 报酬字段为负数           | Application Service  | `DEMAND_REWARD_NEGATIVE`    |
| 400     | 40263 | 截止时间必须是未来的时间    | 截止时间早于或等于当前时间     | Application Service  | `DEMAND_DEADLINE_PAST`      |

### 删除需求（DELETE /api/contents/demands/{contentId}）

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40200,40201,40202

| HTTP状态码 | code  | message  | 说明            | 异常抛出位置                 | 枚举名                       |
|---------|-------|----------|---------------|------------------------|---------------------------|
| 200     | 20000 | 删除成功     | 需求删除成功        |                        |                           |      |
| 400     | 40264 | 需求正处于进行中 | 需求正处于进行中，无法删除 | Domain Content Service | `DEMAND_ALREADY_ASSIGNED` |

### 发布资讯（POST /api/contents/information）

- 流程说明：

1. 用户行为：用户在已登录状态下，在发布页面填写资讯的标题、描述、标签等信息，附带可选图片，点击发布按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将资讯表单数据发送到后端的发布资讯接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析资讯信息。
    - Application Service：校验请求参数（标题、描述不能为空），调用 Domain Content Service 进行发布资讯逻辑处理。
    - Domain Content Service：创建资讯内容对象，设置发布者信息与内容状态，通过 Repository 接口将资讯内容保存到数据库（通过 JPA）。
    - Repository：与数据库交互，保存资讯内容，将 JPA 保存结果返回给 Domain Content Service。
    - Domain Content Service：将发布结果返回给 Application Service。
    - Application Service：将发布结果返回给 Controller。
    - Controller：将发布结果返回给前端。
4. 前端处理：前端根据返回结果提示发布成功或显示错误消息，成功时跳转到资讯详情页。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40111,40112

| HTTP状态码 | code  | message           | 说明           | 异常抛出位置              | 枚举名                       |
|---------|-------|------------------|--------------|---------------------|-----------------------------|
| 200     | 20000 | 发布成功            | 资讯发布成功       |                     |                             |
| 400     | 40250 | 标题不能为空          | 标题字段为空       | Application Service  | `CONTENT_TITLE_BLANK`       |
| 400     | 40251 | 标题长度不能超过100字符  | 标题字段超出长度限制   | Application Service  | `CONTENT_TITLE_TOO_LONG`    |
| 400     | 40252 | 描述不能为空          | 描述字段为空       | Application Service  | `CONTENT_DESCRIPTION_BLANK` |
| 400     | 40253 | 描述长度不能超过1000字符  | 描述字段超出长度限制   | Application Service  | `CONTENT_DESCRIPTION_TOO_LONG` |

### 删除资讯（DELETE /api/contents/information/{contentId}）

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40200,40201,40202

| HTTP状态码 | code  | message | 说明     | 异常抛出位置 | 枚举名 |
|---------|-------|---------|--------|--------|-----|
| 200     | 20000 | 删除成功    | 资讯删除成功 |        |     |                           |      |

### 获取需求列表/咨询列表（GET /api/contents/demands）（GET /api/contents/information）

- 约束：

* 页码 page 从 1 开始，pageSize 最大不超过 20。

- 响应表：

* 通用错误码响应：40200,40201,40202

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-----------|------------|------|
| 200     | 20000 | 获取成功      | 成功获取需求列表  |            |      |

### 获取需求详情（GET /api/contents/demands/{contentId}）

- 流程说明：

1. 用户行为：用户（已登录或未登录均可）在浏览需求列表时点击某条需求，进入需求详情页面。
2. 前端处理：前端发送请求到后端的获取需求详情接口，若用户已登录则附带 Token。
3. 后端处理：
    - Controller：从请求路径中解析内容标识。
    - Application Service：调用 Domain Content Service 进行获取需求详情逻辑处理。
    - Domain Content Service：通过 Repository 接口查询数据库中的需求内容（通过 JPA），将需求详情与关联数据返回给 Application Service。
    - Repository：与数据库交互，查询需求内容，将 JPA 查询结果返回给 Domain Content Service。
    - Domain Content Service：将需求详情返回给 Application Service。
    - Application Service：将需求详情返回给 Controller。
    - Controller：将需求详情返回给前端。
4. 前端处理：前端根据返回的需求详情更新详情页面的显示。

- 响应表：

* 通用错误码响应：40200,40201,40202

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-----------|------------|------|
| 200     | 20000 | 获取成功      | 成功获取需求详情  |            |      |

### 获取资讯详情（GET /api/contents/information/{contentId}）

- 流程说明：

1. 用户行为：用户（已登录或未登录均可）在浏览资讯列表时点击某条资讯，进入资讯详情页面。
2. 前端处理：前端发送请求到后端的获取资讯详情接口，若用户已登录则附带 Token。
3. 后端处理：
    - Controller：从请求路径中解析内容标识。
    - Application Service：调用 Domain Content Service 进行获取资讯详情逻辑处理。
    - Domain Content Service：通过 Repository 接口查询数据库中的资讯内容（通过 JPA），将资讯详情与关联数据返回给 Application Service。
    - Repository：与数据库交互，查询资讯内容，将 JPA 查询结果返回给 Domain Content Service。
    - Domain Content Service：将资讯详情返回给 Application Service。
    - Application Service：将资讯详情返回给 Controller。
    - Controller：将资讯详情返回给前端。
4. 前端处理：前端根据返回的资讯详情更新详情页面的显示。

- 响应表：

* 通用错误码响应：40200,40201,40202

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-----------|------------|------|
| 200     | 20000 | 获取成功      | 成功获取资讯详情  |            |      |

### 收藏内容（POST /api/contents/{contentId}/favorites）

- 流程说明：

1. 用户行为：用户在已登录状态下，在内容详情页点击收藏按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将内容标识发送到后端的收藏接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析内容标识。
    - Application Service：调用 Domain Content Service 进行收藏逻辑处理。
    - Domain Content Service：通过 Repository 接口查询数据库中的内容信息，确认内容存在且未被删除，创建收藏关系记录，保存到数据库（通过 JPA）。
    - Repository：与数据库交互，保存收藏记录，将 JPA 保存结果返回给 Domain Content Service。
    - Domain Content Service：将收藏结果返回给 Application Service。
    - Application Service：将收藏结果返回给 Controller。
    - Controller：将收藏结果返回给前端。
4. 前端处理：前端根据返回结果更新收藏按钮的状态，如变为已收藏。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40200,40201,40202

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-----------|------------|------|
| 200     | 20000 | 收藏成功      | 内容收藏成功    |            |      |

### 取消收藏（DELETE /api/contents/{contentId}/favorites）

- 流程说明：

1. 用户行为：用户在已登录状态下，在内容详情页或收藏列表中点击取消收藏按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将内容标识发送到后端的取消收藏接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析内容标识。
    - Application Service：调用 Domain Content Service 进行取消收藏逻辑处理。
    - Domain Content Service：通过 Repository 接口查询数据库中的收藏记录，确认收藏关系存在，删除收藏记录（通过 JPA）。
    - Repository：与数据库交互，删除收藏记录，将 JPA 删除结果返回给 Domain Content Service。
    - Domain Content Service：将取消收藏结果返回给 Application Service。
    - Application Service：将取消收藏结果返回给 Controller。
    - Controller：将取消收藏结果返回给前端。
4. 前端处理：前端根据返回结果更新收藏按钮的状态，如变为未收藏。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40200,40201,40202

| HTTP状态码 | code  | message     | 说明          | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-------------|------------|------|
| 200     | 20000 | 取消收藏成功    | 内容取消收藏成功    |            |      |

### 点赞 （POST /api/contents/information/{contentId}/likes）

### 取消点赞（DELETE /api/contents/information/{contentId}/likes）

## Comment Service

### 发表评论（POST /api/comments）

- 流程说明：

1. 用户行为：用户在已登录状态下，在内容详情页或纠纷详情页的评论区输入评论内容，点击发表按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将评论内容及目标信息发送到后端的发表评论接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析评论信息。
    - Application Service：校验请求参数（评论内容不能为空），调用 Domain Comment Service 进行发表评论逻辑处理。
    - Domain Comment Service：创建评论对象，设置评论者信息与目标信息，通过 Repository 接口将评论保存到数据库（通过 JPA）。
    - Repository：与数据库交互，保存评论，将 JPA 保存结果返回给 Domain Comment Service。
    - Domain Comment Service：将发表结果返回给 Application Service。
    - Application Service：将发表结果返回给 Controller。
    - Controller：将发表结果返回给前端。
4. 前端处理：前端根据返回结果将新评论添加到评论区或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message           | 说明        | 异常抛出位置               | 枚举名                        |
|---------|-------|------------------|-----------|----------------------|------------------------------|
| 200     | 20000 | 评论发表成功         | 评论发表成功    |                      |                              |
| 400     | 40270 | 评论内容不能为空       | 评论内容为空    | Application Service   | `COMMENT_CONTENT_BLANK`      |
| 400     | 40271 | 评论内容长度不能超过500字符 | 评论内容超出长度限制 | Application Service   | `COMMENT_CONTENT_TOO_LONG`   |

### 删除评论（DELETE /api/comments/{commentId}）

- 流程说明：

1. 用户行为：用户在已登录状态下，在自己的评论旁点击删除按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将评论标识发送到后端的删除评论接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求路径中解析评论标识。
    - Application Service：调用 Domain Comment Service 进行删除评论逻辑处理。
    - Domain Comment Service：通过 Repository 接口查询数据库中的评论信息，确认评论存在且属于当前用户，将评论状态置为已删除，保存更新到数据库（通过 JPA）。
    - Repository：与数据库交互，保存评论状态更新，将 JPA 保存结果返回给 Domain Comment Service。
    - Domain Comment Service：将删除结果返回给 Application Service。
    - Application Service：将删除结果返回给 Controller。
    - Controller：将删除结果返回给前端。
4. 前端处理：前端根据返回结果移除评论区中的该评论或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112,40200,40201,40202

| HTTP状态码 | code  | message     | 说明              | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-----------------|------------|------|
| 200     | 20000 | 删除成功      | 评论删除成功          |            |      |

### 获取评论列表（GET /api/comments）

- 查询约束：

两种查询方式，通过api接口区分：
1. 根据评论所属的内容或纠纷进行查询，contentId 和 disputeId 只能提供一个。带分类的参数：
    content：GET /api/comments?contentId={contentId}
    dispute：GET /api/comments?disputeId={disputeId}
2. 根据父评论进行查询，parentCommentId 可选，提供则查询该父评论下的子评论。
   只能提供一级子评论的列表查询，子评论的 parentCommentId 指向父评论的 commentId。
    GET /api/comments?parentCommentId={parentCommentId}

- 查询结果：

与Content列表不同，Conmment应当直接包含评论内容、评论者信息（昵称、头像）等展示所需的全部信息，不需要前端进行额外查询。

- 响应表：

* 通用错误码响应：40200,40201,40202

| HTTP状态码 | code  | message     | 说明        | 异常抛出位置     | 枚举名 |
|---------|-------|------------|-----------|------------|------|
| 200     | 20000 | 获取成功      | 成功获取评论列表  |            |      |

### 点赞（POST /api/comments/{commentId}/likes）

### 取消点赞（DELETE /api/comments/{commentId}/likes）



