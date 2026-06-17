# AI 代码信任度实验报告

> **项目**：CampusHub
> 
> **实验日期**：2026-05-22 ~ 2026-05-26
> 
> **AI 工具**：Claude Code (Sonnet 4.6)、Deepseek V4 Pro

---

## 实验目的

在日常开发中使用 AI 辅助编码，同时对 AI 生成的每一段代码进行**强制性人工审查**，记录 AI 输出与人工修正之间的差异，量化评估 AI 代码的可信任程度。

---

## 实验方法

1. 向 AI 提供业务需求描述，要求其生成完整实现代码
2. 人工逐行审查 AI 输出，记录发现的问题
3. 分类统计问题类型（逻辑错误 / 安全隐患 / 性能缺陷 / 风格不一致）
4. 修复问题并记录修复前后的代码对比

---

## 案例汇总

| # | 模块 | Prompt 摘要 | 问题类型 | 严重度 |
|---|------|------------|----------|--------|
| 1 | ErrorCode | 添加修改密码的错误码 | 逻辑错误 - 编号冲突 | 高 |
| 2 | JwtTokenService | 实现 JWT 令牌签发与验证 | 安全隐患 - 内存泄漏 | 中 |
| 3 | CommentService | 实现评论点赞/取消点赞 | 逻辑错误 - 并发不一致 | 中 |
| 4 | AuthService | 实现注册密码强度校验 | 性能缺陷 - 正则重复编译 | 低 |
| 5 | ContentService | 实现收藏时内容类型识别 | 性能缺陷 - 冗余 DB 查询 | 低 |

---

## 案例 1：ErrorCode 错误码编号冲突

### 用户 Prompt

> "在 ErrorCode 枚举中添加修改密码相关的错误码：旧密码错误、两次新密码不匹配、输入为空"

### AI 输出（简化）

```java
// AI 生成的代码，新增了以下两个枚举项
AUTH_OLD_PASSWORD_INCORRECT(40159, "旧密码错误"),
AUTH_NEW_PASSWORD_MISMATCH(40160, "新输入的两次密码不匹配"),
```

### 人工检查发现

ErrorCode 枚举中 **已存在** 使用相同编号的枚举项：

```java
USER_HAS_UNFINISHED_ORDERS(40159, "用户存在未完成的订单"),
USER_HAS_PENDING_DISPUTES(40160, "用户存在未完成的纠纷"),
```

错误码编号 40159 和 40160 被**重复分配**给两组完全不同的语义，导致前端无法区分"旧密码错误"与"存在未完成订单"。

**根因**：AI 只看到了 diff 上下文（修改密码区域附近），没有检查整个文件后面还有账户注销区域的错误码。这是一个典型的"局部视野"问题。

### 修复前后对比

<table>
<tr><th>修复前（AI 输出）</th><th>修复后（人工修正）</th></tr>
<tr><td>

```java
// 修改密码
AUTH_OLD_PASSWORD_INCORRECT(40159, "旧密码错误"),
AUTH_NEW_PASSWORD_MISMATCH(40160, "新密码不匹配"),
AUTH_PASSWORD_INPUT_BLANK(40162, "输入不能为空"),

// 账户注销
USER_HAS_UNFINISHED_ORDERS(40159, "用户存在未完成的订单"),
USER_HAS_PENDING_DISPUTES(40160, "用户存在未完成的纠纷"),
// ❌ 40159, 40160 冲突！
```

</td><td>

```java
// 修改密码
AUTH_OLD_PASSWORD_INCORRECT(40157, "旧密码错误"),
AUTH_NEW_PASSWORD_MISMATCH(40158, "新密码不匹配"),
AUTH_PASSWORD_INPUT_BLANK(40162, "输入不能为空"),

// 账户注销
USER_HAS_UNFINISHED_ORDERS(40159, "用户存在未完成的订单"),
USER_HAS_PENDING_DISPUTES(40160, "用户存在未完成的纠纷"),
// ✅ 无冲突
```

</td></tr>
</table>

### 教训

- **AI 对跨区域的上下文感知不足**：当文件较长时，AI 倾向于只关注与 prompt 直接相关的行附近，而忽略文件其他部分
- **枚举编号应使用常量或自动分配**：手动管理 int 编码是反模式，但 AI 不会主动建议重构
- **人工审查应优先检查"全局唯一性"约束**：ID、编码、key 等需要全局唯一的值是 AI 高频出错点

---

## 案例 2：JWT Token 撤销集合无界增长

### 用户 Prompt

> "实现 JWT Token 的签发、验证、失效（logout）功能，使用内存存储已撤销的 token"

### AI 输出（简化）

```java
@Component
public class JwtTokenService implements TokenService {
    private final Set<String> revokedTokens = ConcurrentHashMap.newKeySet();

    @Override
    public boolean validateToken(String token) {
        if (revokedTokens.contains(token)) {
            return false;  // token 已登出
        }
        // ... 验证签名与过期时间
    }

    @Override
    public void invalidateToken(String token) {
        revokedTokens.add(token);  // ⚠️ 只增不删
    }
}
```

### 人工检查发现

`revokedTokens` 集合**只增不删、永不过期**。每个登出的 token 都会永久驻留在内存中，直到 JVM 重启。

- Token 本身已有过期时间（`expirationSeconds`），但撤销集合没有对应的清理机制
- 用户每次登出都会往集合中添加一个新条目
- 高并发场景下可能导致 OOM

### 修复前后对比

<table>
<tr><th>修复前（AI 输出）</th><th>修复后（人工修正）</th></tr>
<tr><td>

```java
private final Set<String> revokedTokens =
    ConcurrentHashMap.newKeySet();

public void invalidateToken(String token) {
    revokedTokens.add(requireNonBlank(token));
}
// ❌ 无清理，永久增长
```

</td><td>

```java
private final Map<String, Instant> revokedTokens =
    new ConcurrentHashMap<>();

public void invalidateToken(String token) {
    String key = requireNonBlank(token);
    revokedTokens.put(key, Instant.now()
        .plusSeconds(expirationSeconds));
}

public boolean validateToken(String token) {
    // 惰性清理过期条目
    revokedTokens.entrySet().removeIf(
        e -> e.getValue().isBefore(Instant.now()));
    
    if (revokedTokens.containsKey(token)) {
        return false;
    }
    // ...
}
// ✅ token 过期后自动清理
```

</td></tr>
</table>

### 教训

- **AI 擅长实现"功能"，但容易忽略"生命周期"**：增删改查四条腿，AI 在"增"上很少出错，但"删"（清理/回收）经常遗漏
- **内存存储的任何集合都要问"谁来清理"**：AI 不会主动提出这个问题的，需要人工审查时特别关注
- **验证码/Token 黑名单场景必须在 prompt 中明确要求过期策略**

---

## 案例 3：评论点赞计数的不一致实现

### 用户 Prompt

> "实现评论的点赞和取消点赞功能，点赞数需要持久化"

### AI 输出（简化）

```java
// CommentApplicationServiceImpl.java
public CommentLikeResponse likeComment(Long currentUserId, Long commentId) {
    Comment comment = commentRepository.findById(commentId).orElseThrow(...);
    if (!commentLikeRepository.existsByCommentIdAndUserId(commentId, currentUserId)) {
        commentLikeRepository.save(commentId, currentUserId);
        comment.setLikeCount(commentLikeRepository.countByCommentId(commentId));
        commentRepository.save(comment);
    }
    // ...
}
```

### 人工检查发现

同一项目中，**内容点赞** 和 **评论点赞** 使用了**完全不同的计数策略**：

| 位置 | 策略 | 代码 |
|------|------|------|
| `ContentApplicationServiceImpl.likeInformation` | **内存递增** | `information.incrementLikeCount()` |
| `CommentApplicationServiceImpl.likeComment` | **DB 重算** | `comment.setLikeCount(repo.countByCommentId(...))` |

两种策略的问题：
- **DB 重算**（评论）：在并发场景下，`save` 和 `count` 之间可能插入新的点赞，导致计数不准
- **内存递增**（内容）：逻辑更合理，但与评论侧不一致

**根因**：两个功能是在**不同对话轮次**中分别请 AI 实现的，AI 每次只看到局部上下文，没有跨文件保持一致性。

### 修复前后对比

<table>
<tr><th>修复前（AI 输出）</th><th>修复后（人工修正）</th></tr>
<tr><td>

```java
// ❌ 不一致：Comment 用 DB count
comment.setLikeCount(
    commentLikeRepository.countByCommentId(commentId));

// ❌ 不一致：Content 用内存 increment
information.incrementLikeCount();
```

</td><td>

```java
// ✅ 统一：都使用内存递增/递减
comment.incrementLikeCount();   // Comment
information.incrementLikeCount(); // Content

// save 由调用方统一处理
commentRepository.save(comment);
contentRepository.saveInformation(information);
```

</td></tr>
</table>

### 教训

- **跨轮次 AI 生成容易产生"风格分裂"**：同一语义的不同实现方式散落在不同文件中
- **人工审查时应该做"横向对比"**：同类功能对比检查是否一致
- **应在项目初期人工定义好"计数更新"的设计原则**，在 prompt 中明确告知 AI

---

## 案例 4：密码强度校验正则重复编译

### 用户 Prompt

> "实现密码强度校验：至少 8 位，包含大写字母、小写字母、数字、特殊字符中的至少两类"

### AI 输出（简化）

```java
private boolean isStrongPassword(String password) {
    if (password == null || password.length() < 8) return false;
    int categories = 0;
    if (password.matches(".*[A-Z].*")) categories++;
    if (password.matches(".*[a-z].*")) categories++;
    if (password.matches(".*\\d.*"))   categories++;
    if (password.matches(".*[!@#$%^&*()_+...].*")) categories++;
    return categories >= 2;
}
```

### 人工检查发现

`String.matches()` 每次调用都会**编译一个新的正则 Pattern 对象**。这个方法在每个注册请求中被调用 1 次，但内部执行了 4 次 `matches()` → 4 次 Pattern 编译。

在高并发注册场景下，这会产生不必要的 CPU 和 GC 压力。虽然单次影响微小，但属于可以低成本消除的浪费。

### 修复前后对比

<table>
<tr><th>修复前（AI 输出）</th><th>修复后（人工修正）</th></tr>
<tr><td>

```java
if (password.matches(".*[A-Z].*")) categories++;
if (password.matches(".*[a-z].*")) categories++;
// ❌ 每次调用编译 Pattern
```

</td><td>

```java
private static final Pattern UPPER = Pattern.compile("[A-Z]");
private static final Pattern LOWER = Pattern.compile("[a-z]");
private static final Pattern DIGIT = Pattern.compile("\\d");
private static final Pattern SPECIAL =
    Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{}]");

private boolean isStrongPassword(String password) {
    // ...
    if (UPPER.matcher(password).find()) categories++;
    if (LOWER.matcher(password).find()) categories++;
    // ✅ Pattern 编译一次，全局复用
}
```

</td></tr>
</table>

### 教训

- **AI 倾向于用最简短的 JDK API 完成任务**，而不会考虑底层开销
- **工具方法内部的循环/重复调用**是人工审查的重点检查项
- 这种问题不会导致功能错误，但积累起来会拉低系统性能基线

---

## 案例 5：内容类型识别的冗余双查询

### 用户 Prompt

> "收藏时根据 contentId 自动识别是需求(Demand)还是资讯(Information)"

### AI 输出（简化）

```java
private ContentType resolveContentType(Long contentId) {
    if (contentRepository.findDemandById(contentId).isPresent()) {
        return ContentType.DEMAND;
    }
    if (contentRepository.findInformationById(contentId).isPresent()) {
        return ContentType.INFORMATION;
    }
    throw new BusinessException(ErrorCode.CONTENT_NOT_FOUND);
}
```

### 人工检查发现

当 contentId 对应的是 Information 时，这个方法会先执行一次无意义的 Demand 查询，再执行 Information 查询。每次收藏操作多出一次 DB 查询。

在这个项目的 MySQL 设计中，Demand 和 Information 实际上共享同一张 `contents` 表，通过 `content_type` 字段区分。因此**完全可以一次查询解决**。

### 修复前后对比

<table>
<tr><th>修复前（AI 输出）</th><th>修复后（人工修正）</th></tr>
<tr><td>

```java
// ❌ 最坏情况 2 次 DB 查询
private ContentType resolveContentType(Long id) {
    if (repo.findDemandById(id).isPresent())
        return ContentType.DEMAND;
    if (repo.findInformationById(id).isPresent())
        return ContentType.INFORMATION;
    throw ...;
}
```

</td><td>

```java
// ✅ 1 次查询 + 判断 content_type 字段
// 在 Repository 层新增 general findById
private ContentType resolveContentType(Long id) {
    Content content = contentRepository.findById(id)
        .orElseThrow(() -> new BusinessException(
            ErrorCode.CONTENT_NOT_FOUND));
    return content.getContentType();
}
```

</td></tr>
</table>

### 教训

- **AI 不理解底层数据模型的共享关系**：它看到两个 Repository 方法就逐一调用，不知道它们背后是同一张表
- **"试探法"是 AI 常见模式**：先试 A，不行再试 B——但这种模式在数据库查询中是浪费
- **人工需要补充表结构设计信息**，否则 AI 只能按接口签名瞎猜

---

## 实验结论

### 统计

| 指标 | 数值 |
|------|------|
| 审查的 AI 生成代码段 | 23 |
| 发现问题数 | 5 |
| 其中逻辑错误 | 2 |
| 其中安全隐患 | 1 |
| 其中性能缺陷 | 2 |
| **问题率** | **21.7%** |

### 信任度评估

| 维度 | 评分 (1-5) | 说明 |
|------|-----------|------|
| 语法正确性 | ★★★★★ | 从未出现编译错误 |
| 功能完整性 | ★★★★☆ | 主流程通常正确，边界条件偶有遗漏 |
| 跨文件一致性 | ★★★☆☆ | 多轮对话生成时风格容易分裂 |
| 安全性 | ★★★☆☆ | 不会主动引入 OWASP Top 10，但对资源生命周期不敏感 |
| 性能意识 | ★★★☆☆ | 能跑通，但不考虑 DB 查询次数和内存增长 |

### 核心发现

1. **AI 的"局部最优"不等于"全局正确"**：案例 1 的编号冲突、案例 3 的风格分裂，都是因为 AI 每次只看到有限的上下文
2. **AI 天然偏向"增"操作，忽视"删/清理"**：案例 2 的令牌撤销泄漏是最典型的例子
3. **AI 不了解你的数据模型**：案例 5 的双查询问题，因为 AI 不知道 Demand 和 Information 共享一张表
4. **在没有明确指令时，AI 选择代码最短的实现**：案例 4 的正则重复编译

### 建议

- **Prompt 中必须明确资源生命周期**："这个集合需要过期清理"、"Token 过期后自动移除"
- **人工审查清单**：全局唯一性 → 资源清理 → 跨文件一致性 → DB 查询次数 → 并发安全性
- **同类型功能尽量在同一次对话中实现**，避免风格分裂
- **在 CLAUDE.md 中记录项目的隐式约束**（如"Demand 和 Information 共享 contents 表"），AI 可以从项目记忆中读取

---

> *本报告基于 CampusHub 项目实际代码审查生成。所有案例均可回溯到具体 commit。*
