# AI 调试对决实验报告

## 5.2 关键实验二 —— "AI 调试对决"

团队在集成过程中选择 3 个有代表性的 Bug（均为阻塞级别），比较纯人工调试和 AI 辅助调试的差异。

---

### 实验记录表

| Bug # | Bug 描述 | 纯人工定位耗时 | AI 辅助定位耗时 | AI 定位是否准确 | AI 修复方案是否可用 | 最终方案来源 |
|-------|---------|---------|----------------|----------------|-------------------|-------------|
| 1 | 评价创建状态检查错误（死锁） | 约5分钟    | 约 30 秒 | 准确 | 可用，与人工方案一致 | AI 建议 |
| 4 | 订单 pendingReviewFlag 持久化断层（跨 3 层 4 处缺失） | 约10分钟   | 约 2 分钟 | 准确 | 可用，但需人工补充 JPA 列映射细节 | AI 建议 + 人工补充 |
| 9 | 前端个人空间 "current" 用户 ID 解析 500 错误 | 约20分钟   | 约 20 秒 | 准确 | 可用，与人工方案一致 | AI 建议 |

---

### 各 Bug 处理流程

---

#### Bug #1：评价创建状态检查错误

**问题描述**

`createReview` 方法中，创建评价前的状态检查要求订单状态为 `COMPLETED`，但根据状态机设计，双方确认完成后订单进入 `PENDING_REVIEW`，此时才能创建评价；`COMPLETED` 是双方都评价完才会达到的终态。这形成死锁——永远无法创建任何评价。

**纯人工调试**

| 步骤 | 记录                             |
|------|--------------------------------|
| 1. 问题描述 | 和上面一致                          |
| 2. 定位耗时 | 约5分钟，通过单步测试进行定位，先定位上层阻塞函数，再深入  |
| 3. 定位准确度 | 准确，可识别到状态机的判断错误                |
| 4. 修复方案 | 更改状态判断机制，使得判断符合正确的状态流转机制       |
| 5. 方案质量 | 可行，这是逻辑上的问题，来源自新的状态添加未同步更改判断机制 |
| 6. 最终修复 | 将条件判断修改为正确的判断                  |

**AI 辅助调试**

| 步骤 | 记录 |
|------|------|
| 1. 问题描述 | 将 `createReview` 方法代码（约 30 行）和状态机流转图（`IN_PROGRESS → PENDING_REVIEW → COMPLETED`）提供给 AI，同时附上报错信息 `ORDER_NOT_COMPLETED` |
| 2. 定位耗时 | 约 30 秒。AI 在看到状态机流转图和代码后，立即指出 `COMPLETED` 是终态而非创建评价的前置状态，应检查 `PENDING_REVIEW` |
| 3. 定位是否准确 | 准确。AI 正确识别了状态机死锁根因：`COMPLETED` 状态的出现依赖评价创建完成，而评价创建又要求状态为 `COMPLETED`，形成循环依赖 |
| 4. AI 修复方案 | 将条件 `order.getStatus() != OrderStatus.COMPLETED` 改为 `order.getStatus() != OrderStatus.PENDING_REVIEW` |
| 5. 方案是否引入新问题 | 否。修改仅涉及一行条件判断，边界情况（IN_PROGRESS 状态尝试评价）仍会被正确拦截 |
| 6. 最终方案来源 | 采纳 AI 建议，与人工分析结论完全一致 |

**类型特征**：单体方法内的枚举常量误用，属于局部逻辑错误。上下文仅需状态机定义 + 当前方法代码即可定位。

---

#### Bug #4：订单 pendingReviewFlag 持久化断层

**问题描述**

`Order.confirmReview()` 依赖 `pendingReviewFlag` 位标志实现"双方评价完才转移状态"机制，但该字段在 3 个文件、4 处位置缺失映射：`Order.java` 缺 getter/setter、`OrderJpaEntity.java` 缺 JPA 列映射、`MysqlOrderRepository.java` 的 `toEntity()` 和 `toDomain()` 均未映射。导致位标志从未写入数据库，每次评价都从 0 开始，`pendingReviewFlag` 永远达不到 3（双方），状态永远停在 `PENDING_REVIEW`。

**纯人工调试**

| 步骤 | 记录                        |
|------|---------------------------|
| 1. 问题描述 | 和上面一致                     |
| 2. 定位耗时 | 约10min                    |
| 3. 定位准确度 | 准确，但是多层修复的困难度较大           |
| 4. 修复方案 | 逐层进行映射修复                  |
| 5. 方案质量 | 一般，因为Bug跨越多个层，需要反复定位修改    |
| 6. 最终修复 | 描述Bug原因，定位Bug影响，依靠AI做批量修改 |

**AI 辅助调试**

| 步骤 | 记录 |
|------|------|
| 1. 问题描述 | 将 3 个相关文件（`Order.java`、`OrderJpaEntity.java`、`MysqlOrderRepository.java`）的完整代码提供给 AI，描述现象："双方都评价后订单状态仍为 PENDING_REVIEW，不会变为 COMPLETED" |
| 2. 定位耗时 | 约 2 分钟。AI 需要逐一对比领域对象字段 → JPA 实体映射 → Repository 双向转换，涉及 3 个文件 4 处位置 |
| 3. 定位是否准确 | 准确。AI 逐层检查后列出 4 处缺失清单：(1) Order.java 缺 getter/setter，(2) OrderJpaEntity.java 缺 `@Column` 声明，(3) toEntity() 未写入，(4) toDomain() 未读取。全部命中 |
| 4. AI 修复方案 | 在 4 处位置分别添加映射代码。JPA 列映射部分 AI 给出了 `@Column(name = "pending_review_flag")` 但未指定 `nullable = false`，需要人工根据数据库 schema 补充 |
| 5. 方案是否引入新问题 | 基本不引入。唯一风险是 JPA 列约束细节（如 `nullable`、默认值）需人工对照数据库 DDL 确认，否则可能因约束不匹配导致 DDL 校验异常 |
| 6. 最终方案来源 | AI 建议 + 人工补充 JPA 列约束细节。核心映射逻辑由 AI 定位并修复，人工确认数据库 schema 一致性 |

**类型特征**：跨层持久化断层，涉及领域层/JPA 层/仓储层的映射一致性。AI 需要同时看到全部相关文件才能完整定位；若只提供单个文件，可能只找到部分缺失。

---

#### Bug #9：前端个人空间 "current" 用户 ID 解析 500 错误

**问题描述**

访问 `/personal-space` 时，路由无 `userId` 参数，`PersonalSpaceView.vue` 将 `userId` 设为字符串 `"current"`。`userApi.js` 的 `resolveCurrentUserId()` 仅检查 `fallbackUserId` 是否为 falsy，而 `"current"` 是 truthy 字符串，直接拼入 URL `/api/users/current`。后端 `@PathVariable Long userId` 无法解析 `"current"`，抛出 `NumberFormatException` → 500。

**纯人工调试**

| 步骤 | 记录                                |
|------|-----------------------------------|
| 1. 问题描述 | 和上面一致                             |
| 2. 定位耗时 | 约20分钟                             |
| 3. 定位准确度 | 较低，需要从前端进行全链路调查，人工调查效率较低          |
| 4. 修复方案 | 在前端添加解析函数，保证可正确传递id               |
| 5. 方案质量 | 高，设计逻辑确实，补充逻辑可正常工作                |
| 6. 最终修复 | 在前端添加解析函数，根据操作进行不同的识别，保证传递的是对应的id |

**AI 辅助调试**

| 步骤 | 记录 |
|------|------|
| 1. 问题描述 | 提供浏览器控制台报错信息 `GET /api/users/current → 500`、`userApi.js` 中 `resolveCurrentUserId` 函数代码、`PersonalSpaceView.vue` 中 `userId` 计算逻辑 |
| 2. 定位耗时 | 约 20 秒。AI 看到 `NumberFormatException` + `"current"` 字符串 + `@PathVariable Long` 即定位根因 |
| 3. 定位是否准确 | 准确。AI 指出 `"current"` 字符串未被拦截的原因：`resolveCurrentUserId` 仅检查 falsy 值（`if (fallbackUserId)`），而 `"current"` 是 truthy 字符串，直接穿透 |
| 4. AI 修复方案 | 在 `resolveCurrentUserId` 中添加 `"current"` 和 `"self"` 关键字的识别逻辑，命中时从 localStorage 读取真实用户 ID。同时建议在各 API 函数（`getUserProfile`、`getUserDemands` 等）调用前统一调用 `resolveCurrentUserId` |
| 5. 方案是否引入新问题 | 否。修改仅改变 `resolveCurrentUserId` 的内部判断逻辑，不影响已有正常数字 ID 的传递路径 |
| 6. 最终方案来源 | 采纳 AI 建议，与人工方案一致 |

**类型特征**：前后端类型不匹配 + 边界条件处理缺陷。报错信息明确（`NumberFormatException`），链路上每个环节的代码逻辑清晰，AI 可快速沿调用链定位。

---

### 分析问题

#### 1. AI 在哪类 Bug 上表现较好？

- **报错信息明确的 Bug**（如 Bug #9 的 `NumberFormatException`、Bug #1 的 `ORDER_NOT_COMPLETED`）：异常消息直接指向问题点，AI 沿调用链快速回溯即可定位
- **局部逻辑错误**（如 Bug #1 的枚举常量误用）：问题局限在单个方法或少量代码中，AI 在完整上下文中能准确对比"应然"和"实然"
- **类型/边界条件缺陷**（如 Bug #9 的 truthy 检查遗漏）：属于常见编程模式错误，AI 训练数据中有大量类似案例

#### 2. AI 在哪类 Bug 上表现较差？

- **跨层/跨文件持久化断层**（如 Bug #4）：需要同时审查 3 个文件的 4 处位置，且需要理解领域对象 → JPA 实体 → 数据库的完整映射链路。若提供的上下文不完整（例如只给了 Order.java 而没有 JPA 实体和 Repository），AI 可能只定位到缺失 getter/setter 但漏掉 JPA 列映射
- **框架/基础设施细节相关**（如 Bug #4 的 JPA `@Column` 约束）：AI 可能给出功能正确的映射代码，但遗漏数据库 schema 级别的约束（`nullable`、默认值等），需人工对照 DDL 确认

#### 3. AI 是否出现只修表象、不找根因的情况？

本次实验的三个 Bug 中，AI 均定位到了根因而非表象：

- Bug #1：AI 没有止步于"改个状态值就行"，而是指出了状态机循环依赖的根因
- Bug #4：AI 没有只修复 getter/setter，而是系统性地列出四层映射缺失
- Bug #9：AI 没有在 `PersonalSpaceView.vue` 层面绕过问题（如改用数字 ID），而是追溯到 `resolveCurrentUserId` 的 truthy 检查缺陷

但这部分受益于人工在问题描述阶段提供了完整的上下文（状态机图、多文件代码、调用链路）。如果上下文不完整，AI 可能给出的是"绕过问题"而非"修复问题"的建议。

#### 4. 人工提供哪些上下文后，AI 的调试建议明显变好？

- **状态机/流程图**（Bug #1）：仅提供代码时 AI 能定位"状态值不对"，但提供了状态机流转图后，AI 能清晰解释为什么是"死锁"而非简单的常量误用
- **完整的多层代码**（Bug #4）：提供单个文件时 AI 只能发现 getter/setter 缺失；提供 3 个文件后，AI 能系统性地对比每一层的映射完整性
- **完整的调用链代码**（Bug #9）：从前端组件 → API 层 → 后端 Controller 的完整链路，让 AI 能准确定位问题发生在哪一层的哪个判断条件上
- **明确的报错信息**（全部三个 Bug）：异常类型和消息是 AI 定位的起点，缺少报错信息时 AI 只能做静态分析，效率大幅下降
