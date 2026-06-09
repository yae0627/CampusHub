# 测试说明

## 测试分层

```
test/
├── java/.../domain/          # 领域模型单元测试（纯 Java，无 Spring）
├── java/.../application/     # 应用服务测试（Mockito / H2 集成测试）
├── java/.../infrastructure/  # 仓储层测试（H2 集成测试）
├── java/.../interfaces/      # 控制器测试（MockMvc + Mockito）
├── java/.../integration/     # 全链路集成测试（本地 MySQL）
└── java/.../support/         # 测试基础设施
    ├── TestDataFactory.java          # 测试数据工厂
    └── AbstractIntegrationTest.java  # MySQL 集成测试基类
```

## 运行测试

### 日常开发：单元测试

```bash
mvn test
```

使用 H2 内存数据库，无需任何外部依赖，约 30 秒完成。

### 全链路集成测试

```bash
mvn test -Pit
```

**前置条件**：本机 MySQL 服务运行中（默认 `localhost:3306`）。

集成测试连接 `campushub_test` 数据库，首次运行自动建库。全链路流程包括：

1. 用户注册 → 登录
2. 发布需求
3. 协助方接单
4. 双方确认完成
5. 双方互评
6. 订单状态流转验证

测试数据通过事务回滚自动清理，不残留。

### 运行全部测试

```bash
mvn test -DexcludedGroups=none
```

### 运行单个测试类

```bash
mvn test -Dtest="AuthApplicationServiceImplTest"
mvn test -Pit -Dtest="FullChainIntegrationTest"
```

## 技术方案

| 测试类型 | 数据库 | 启动方式 | Profile | 标签 |
|---------|--------|---------|---------|------|
| 单元/应用服务 | H2 内存库 | `@SpringBootTest` | `test` | — |
| 仓储层 | H2 内存库 | `@SpringBootTest` + `@Import` | `test` | — |
| 控制器 | Mock（无数据库） | `@SpringBootTest` + MockMvc | `test` | — |
| 全链路集成 | **本地 MySQL** | `AbstractIntegrationTest` | `integration-test` | `integration-test` |

## 添加新的集成测试

1. 在 `integration/` 包下创建测试类
2. 继承 `AbstractIntegrationTest`
3. 添加标签 `@Tag("integration-test")`

```java
@Tag("integration-test")
class XxxIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private XxxApplicationServiceImpl xxxService;

    @Test
    void testSomething() {
        // 测试逻辑
    }
}
```

建表脚本在类加载时自动执行（`@Sql` BEFORE_TEST_CLASS），测试方法在事务中执行并自动回滚，无需手动清理。

## 前后端联调测试

与前端配合进行全链路手动联调，使用本机 MySQL `campushub` 库，数据持久化不自动回滚。

### 前置条件

- 本机 MySQL 服务运行中（`localhost:3306`）
- 项目根目录的 `init-schema.sql`（18 张表，与集成测试表结构一致）

### 启动步骤

```bash
# 1. 初始化数据库（每次重新测试前执行，会清空所有数据）
mysql -u root -p campushub < ../init-schema.sql

# 2. 启动后端（正常启动，无预置数据）
mvn spring-boot:run

# 2-alt. 启动后端并写入种子数据（用于模拟真实用户场景）
mvn spring-boot:run -Dspring-boot.run.profiles=seed

# 3. 启动前端（在 frontend 目录新终端执行）
cd ../frontend && npm run dev
```

### 种子数据

激活 `seed` profile 后，启动时自动写入 5 个测试用户，身份、信用分、状态严格对应。

| 昵称 | 学号 | 密码 | Identity | CreditScore | CreditLevel | UserStatus |
|------|------|------|----------|-------------|-------------|------------|
| PremiumUser | 202600201 | Pass123! | PREMIUM | 95 | HIGH | NORMAL |
| NormalUserA | 202600202 | Pass123! | NORMAL | 80 | MEDIUM | NORMAL |
| NormalUserB | 202600203 | Pass123! | NORMAL | 75 | MEDIUM | NORMAL |
| PoorUser | 202600204 | Pass123! | POOR | 45 | LOW | **LOCKED** |
| AdminUser | 202600205 | Pass123! | ADMIN | 80 | MEDIUM | NORMAL |

种子数据支持幂等执行 —— 重复启动时已存在的用户会跳过，身份和信用分会更新到预期值。

种子数据实现位于 `infrastructure/seeding/`：
- `SeedDataSet.java` —— 数据载体
- `DatabaseSeeder.java` —— 通过应用服务写入，保证密码正确哈希
- `SeedDataRunner.java` —— `CommandLineRunner`，通过 `@Profile("seed")` 控制

### 配置说明

联调时 `application.yml` 关键配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/campushub  # 使用 campushub 库
  jpa:
    hibernate:
      ddl-auto: none      # JPA 不自动建表，由 init-schema.sql 接管
  sql:
    init:
      mode: never          # 禁止 Spring 自动执行 schema.sql
```

### 与自动化集成测试的区别

| | 自动化集成测试 (`mvn test -Pit`) | 前后端联调 |
|---|---|---|
| 数据库 | `campushub_test` | `campushub` |
| 数据清理 | 事务自动回滚 | 手动执行 `init-schema.sql` |
| 启动方式 | `AbstractIntegrationTest` 基类 | `mvn spring-boot:run` |
| 前端参与 | 否 | 是 |
| 适用阶段 | CI / 后端自测 | 前后端联合调试 |
