# User模块指导文档

## Token 鉴权

用户模块中所有需要登录态的业务接口（如登出、获取个人资料等）在进入具体业务逻辑前，必须先通过 Token 校验。Token 由登录接口签发，前端需在每次请求的 `Authorization` 请求头中携带 `Bearer <token>`。

Token 相关的错误码统一如下，各业务接口不再重复列出：

| HTTP状态码 | code  | message     | 说明                | 异常抛出位置    | 枚举名                  |
|---------|-------|------------|-------------------|-----------|------------------------|
| 401     | 40100 | 认证令牌无效    | Token 签名错误或格式异常      | Controller | `AUTH_TOKEN_INVALID`   |
| 401     | 40101 | 认证令牌缺失    | 请求未携带 Authorization 头 | Controller | `AUTH_TOKEN_MISSING`   |
| 401     | 40102 | 认证令牌过期    | Token 已超出有效期          | Controller | `AUTH_TOKEN_EXPIRED`   |
| 401     | 40103 | 认证令牌已被登出失效 | Token 已被登出失效           | Controller | `AUTH_TOKEN_REVOKED`   |

## 用户状态

所有涉及查询用户信息的业务操作均可能因目标用户的状态抛出以下错误，各业务接口不再重复列出：

| HTTP状态码 | code  | message     | 说明            | 异常抛出位置             | 枚举名                 |
|---------|-------|------------|---------------|--------------------|-----------------------|
| 400     | 40110 | 未找到该用户    | 用户不存在         | Domain User Service | `USER_NOT_FOUND`      |
| 400     | 40111 | 用户已被锁定    | 用户已被锁定        | Domain User Service | `USER_LOCKED`         |
| 400     | 40112 | 该账户已被封禁   | 目标账户已被封禁      | Domain User Service | `USER_BANNED`         |

## Auth Service

### 用户登录（POST /api/auth/login）

- 流程说明：

1. 用户行为：用户在登录界面输入学号和密码，点击登录按钮。
2. 前端处理：前端将用户名和密码发送到后端的登录接口。
3. 后端处理：
    - Controller：接收前端请求与信息，调用Application Service进行登录逻辑处理。
    - Application Service：调用Domain Auth Service进行用户认证。
    - Domain Auth Service：通过Repository接口查询数据库中的用户信息（通过JPA查询）
    - Repository：与数据库交互，查询用户信息，将JPA查询结果返回给Domain Auth Service。
    - Domain Auth Service：先检查用户状态，然后通过PasswordService接口验证密码，通过TokenService生成JWT Token，并将Token返回给Application Service。
    - Application Service：将Token返回给Controller。
    - Controller：将Token返回给前端，前端保存Token以供后续请求使用。
4. 前端处理：前端根据登录结果进行相应的界面更新，如显示错误消息或跳转到用户主页。

- 响应表：

* 通用错误码响应：40110,40112

| HTTP状态码 | code  | message     | 说明             | 异常抛出位置              | 枚举名                        |
|---------|-------|-------------|----------------|---------------------|----------------------------|
| 200     | 20000 | 登录成功        | 用户登录成功，返回Token |                     |                            |
| 400     | 40150 | 请输入正确的学号或密码 | 学号或密码错误        | Domain Auth Service | `AUTH_LOGIN_FAILED`        |
| 400     | 40151 | 输入不能为空      | 学号或密码为空        | Application Service | `AUTH_LOGIN_INPUT_BLANK`  |

### 用户注册（POST /api/auth/register）

- 流程说明：

1. 用户行为：用户在注册界面输入学号、校区、密码和确认密码，点击注册按钮。
2. 前端处理：前端将注册信息发送到后端的注册接口。
3. 后端处理：
    - Controller：接收前端请求与信息，调用Application Service进行注册逻辑处理。
    - Application Service：调用Domain Auth Service进行用户注册。
    - Domain Auth Service：通过Repository接口查询数据库中的用户信息（通过JPA查询），检查学号是否已存在。
    - Repository：与数据库交互，查询用户信息，将JPA查询结果返回给Domain Auth Service。
    - Domain Auth Service：如果学号已存在，返回错误信息；如果学号不存在，使用PasswordService接口加密密码，创建新用户对象，再次调用Repository接口将新用户信息保存到数据库中。
    - Repository：与数据库交互，保存新用户信息，将保存结果返回给Domain Auth Service。
    - Domain Auth Service：将注册结果返回给Application Service。
    - Application Service：将注册结果返回给Controller。
    - Controller：将注册结果返回给前端，前端根据结果进行相应的界面更新，如显示错误消息或跳转到登录界面。
4. 前端处理：前端根据注册结果进行相应的界面更新，如显示错误消息或跳转到登录界面。

- 响应表：

| HTTP状态码 | code  | message | 说明              | 异常抛出位置              | 枚举名 |
|---------|-------|---------|-----------------|---------------------|------|
| 200     | 20000 | 注册成功    | 用户注册成功，返回注册结果   |                     |      |
| 400     | 40152 | 账户已存在   | 数据库已存在账户        | Domain Auth Service | `AUTH_STUDENT_ID_EXISTS` |
| 400     | 40153 | 密码不匹配   | 密码和确认密码不匹配      | Application Service | `AUTH_PASSWORD_MISMATCH` |
| 400     | 40154 | 输入不能为空  | 学号、校区、密码或确认密码为空 | Application Service | `AUTH_REGISTER_INPUT_BLANK`      |
| 400     | 40155 | 学号格式错误  | 学号格式不正确         | Application Service | `VALIDATION_STUDENT_ID_FORMAT` |
| 400     | 40156 | 密码不符合要求 | 密码长度或复杂度不符合要求   | Application Service | `VALIDATION_PASSWORD_WEAK` |


### 用户登出（POST /api/auth/logout）

- 流程说明：

1. 用户行为：用户在已登录状态下点击退出登录按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的登出接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token 不为空。
    - Application Service：调用 Domain Auth Service 进行登出逻辑处理。
    - Domain Auth Service：通过 TokenService 接口将该 Token 加入失效黑名单。
    - Application Service：将登出结果返回给 Controller。
    - Controller：返回成功响应。
4. 前端处理：前端清除本地存储中的 Token，跳转到登录页面。

- 响应表：

| HTTP状态码 | code  | message   | 说明              | 异常抛出位置      | 枚举名                  |
|---------|-------|----------|-----------------|--------------|------------------------|
| 200     | 20000 | 退出登录成功  | 用户退出登录成功        |              |                        |

## User Service

### 获取当前用户个人资料（GET /api/users/me）

- 流程说明：

1. 用户行为：用户在已登录状态下访问个人资料页面。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的获取个人资料接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token 相关信息。
    - Application Service：调用 Domain User Service 进行获取个人资料逻辑处理。
    - Domain User Service：通过 Repository 接口查询数据库中的用户信息（通过 JPA 查询），将用户信息返回给 Application Service。
    - Repository：与数据库交互，查询用户信息，将 JPA 查询结果返回给 Domain User Service。
    - Domain User Service：将用户信息返回给 Application Service。
    - Application Service：将用户信息返回给 Controller。
    - Controller：将用户信息返回给前端。
4. 前端处理：前端根据返回的用户信息更新个人资料页面的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message | 说明                    | 异常抛出位置     | 枚举名 |
|---------|-------|---------|-----------------------|------------|------|
| 200     | 20000 | 获取成功    | 成功获取用户个人资料            |            |      |

### 获取指定用户个人资料（GET /api/users/{userId}）

- 流程说明：

1. 用户行为：用户浏览其他用户的个人资料页面（如点击用户头像或用户名）。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并在 URL 路径或查询参数中携带目标用户的标识，发送到后端的获取指定用户资料接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求中解析目标用户标识。
    - Application Service：调用 Domain User Service 进行获取指定用户资料逻辑处理。
    - Domain User Service：通过 Repository 接口查询数据库中的目标用户信息（通过 JPA 查询），将用户信息返回给 Application Service。
    - Repository：与数据库交互，查询用户信息，将 JPA 查询结果返回给 Domain User Service。
    - Domain User Service：将用户信息返回给 Application Service。
    - Application Service：将用户信息返回给 Controller。
    - Controller：将用户信息返回给前端。
4. 前端处理：前端根据返回的用户信息更新个人资料页面的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message | 说明                   | 异常抛出位置     | 枚举名 |
|---------|-------|---------|----------------------|------------|------|
| 200     | 20000 | 获取成功    | 成功获取用户个人资料           |            |      |

### 更新个人资料（PUT /api/users/{userId}/profile）

- 流程说明：

1. 用户行为：用户在已登录状态下，在个人资料设置页面修改昵称、校区或邮箱，点击保存按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将修改后的资料字段发送到后端的更新个人资料接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析更新资料。
    - Application Service：校验请求参数（校区不允许为空），调用 Domain User Service 进行更新个人资料逻辑处理。
    - Domain User Service：通过 Repository 接口查询数据库中的用户信息，调用更新资料方法，再次调用 Repository 接口保存更新后的用户信息。
    - Repository：与数据库交互，保存用户信息，将 JPA 保存结果返回给 Domain User Service。
    - Domain User Service：将更新结果返回给 Application Service。
    - Application Service：将更新结果返回给 Controller。
    - Controller：将更新结果返回给前端。
4. 前端处理：前端根据返回结果更新 UI 显示，如提示修改成功或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message     | 说明            | 异常抛出位置             | 枚举名                      |
|---------|-------|------------|---------------|--------------------|----------------------------|
| 200     | 20000 | 更新成功      | 用户资料更新成功       |                    |                            |

### 修改密码（PUT /api/users/{userId}/password）

- 流程说明：

1. 用户行为：用户在已登录状态下，在安全设置页面输入旧密码和新密码（含确认新密码），点击修改密码按钮。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，并将旧密码和新密码发送到后端的修改密码接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token，并从请求体中解析密码信息。
    - Application Service：校验请求参数（密码不能为空、新密码两次输入需一致），调用 Domain Auth Service 进行修改密码逻辑处理。
    - Domain Auth Service：通过 Repository 接口查询数据库中的用户信息，使用 PasswordService 接口校验旧密码是否正确，使用 PasswordService 接口对新密码进行加密，调用用户实体的密码变更方法，再次调用 Repository 接口保存更新后的用户信息。
    - Repository：与数据库交互，保存用户信息，将 JPA 保存结果返回给 Domain Auth Service。
    - Domain Auth Service：将修改结果返回给 Application Service。
    - Application Service：将修改结果返回给 Controller。
    - Controller：将修改结果返回给前端。
4. 前端处理：前端根据返回结果更新 UI 显示，如提示修改成功或显示错误消息。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message         | 说明              | 异常抛出位置              | 枚举名                      |
|---------|-------|----------------|-----------------|---------------------|----------------------------|
| 200     | 20000 | 密码修改成功       | 用户密码修改成功        |                     |                            |
| 400     | 40156 | 密码不符合要求      | 新密码长度或复杂度不符合要求   | Application Service  | `VALIDATION_PASSWORD_WEAK` |
| 400     | 40159 | 旧密码错误         | 旧密码验证失败         | Domain Auth Service | `AUTH_OLD_PASSWORD_INCORRECT` |
| 400     | 40160 | 新输入的两次密码不匹配  | 新密码与确认新密码不一致     | Application Service  | `AUTH_NEW_PASSWORD_MISMATCH` |

### 用户注销（DELETE /api/users/{userId}）

- 流程说明：

1. 用户行为：用户在已登录状态下，在安全设置或账户管理页面点击注销账户，并确认操作。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的注销接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token。
    - Application Service：调用 Domain Auth Service 进行注销逻辑处理。
    - Domain Auth Service：通过 Repository 接口查询数据库中的用户信息，确认用户存在且未被封禁，调用 `deactivateAccount()` 方法将用户状态置为停用，调用 TokenService 接口使当前 Token 失效，再次调用 Repository 接口保存更新后的用户信息。
    - Repository：与数据库交互，保存用户信息，将 JPA 保存结果返回给 Domain Auth Service。
    - Domain Auth Service：将注销结果返回给 Application Service。
    - Application Service：将注销结果返回给 Controller。
    - Controller：将注销结果返回给前端。
4. 前端处理：前端清除本地存储中的 Token，跳转到登录页面。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110,40112

| HTTP状态码 | code  | message | 说明     | 异常抛出位置 | 枚举名 |
|---------|-------|---------|--------|--------|-----|
| 200     | 20000 | 注销成功    | 用户注销成功 |        |     |

### 浏览收藏列表（GET /api/users/favorites）

- 流程说明：

1. 用户行为：用户在已登录状态下点击收藏页面，查看已收藏的商品或内容列表。
2. 前端处理：前端从本地存储中取出 Token，放入请求头 `Authorization: Bearer <token>`，发送到后端的浏览收藏列表接口。
3. 后端处理：
    - Controller：从 `Authorization` 请求头中提取 Token，校验 Token。
    - Application Service：调用 Domain User Service 进行浏览收藏逻辑处理。
    - Domain User Service：通过 Repository 接口查询数据库中的收藏数据（通过 JPA 查询），将收藏列表返回给 Application Service。
    - Repository：与数据库交互，查询收藏数据，将 JPA 查询结果返回给 Domain User Service。
    - Domain User Service：将收藏列表返回给 Application Service。
    - Application Service：将收藏列表返回给 Controller。
    - Controller：将收藏列表返回给前端。
4. 前端处理：前端根据返回的收藏列表更新收藏页面的显示。

- 响应表：

* 通用错误码响应：40100,40101,40102,40103,40110

| HTTP状态码 | code  | message | 说明         | 异常抛出位置 | 枚举名 |
|---------|-------|---------|------------|--------|------|
| 200     | 20000 | 获取成功    | 成功获取收藏列表   |        |      |
