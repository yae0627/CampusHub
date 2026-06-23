# CampusHub

校园互助服务平台（CampusHub），面向校园场景提供统一的互助服务入口（如快递代取、学习辅导、二手交易）。

## 1. 项目简介 (Project Introduction)

- **项目名称**：校园互助服务平台 (CampusHub)
- **课程背景**：软件工程与计算 II
- **核心目标**：解决校园信息碎片化与匹配效率低的问题
- **项目周期**：10 周

## 2. 团队成员与角色 (Team Members & Roles)

- **团队名称**：`AI仪仗队？依仗AI队！`
- **成员 A**：郑智文 241880567
- **成员 B**：张苏楠 241880199
- **成员 C**：马宇航 241880054
- **成员 D**：李冠锦 241880129
- **角色轮换计划**：每个阶段更换主导角色，确保需求、架构、开发、测试能力轮转

## 3. 技术栈 (Technology Stack)

- **架构模式**：前后端分离
- **后端**：Spring Boot、JDK 17、Maven
- **前端**：Vue 3、Vite、Node.js 20+
- **数据库**：MySQL 8.x
- **AI 工具链**：GitHub Copilot、Gemini

## 4. Git 仓库与分支策略

### 源码仓库

| 平台 | 地址 | 说明 |
|------|------|------|
| GitHub | [github.com/yae-miko-0627/CampusHub](https://github.com/yae-miko-0627/CampusHub) | 主仓库（完整源码 + 文档 + CI） |
| NJU GitLab | [git.nju.edu.cn/ai/sec-ii-2026](https://git.nju.edu.cn/ai/sec-ii-2026) | 课程提交（源码，`main` 分支；文档，`docs` 分支） |

```bash
# 克隆主仓库
git clone https://github.com/yae-miko-0627/CampusHub.git

# 克隆 NJU 课程仓库
git clone https://git.nju.edu.cn/ai/sec-ii-2026.git
```

### 分支策略

- 默认分支：`main`
- 集成分支：`dev`
- 功能分支：`feature/<feature-name>`
- 紧急修复：`hotfix/<issue-name>`

详细规范见：`docs/git-branching-strategy.md`

## 5. CI 流水线

项目使用 GitHub Actions，配置文件：`.github/workflows/ci.yml`。

当前包含：
- 后端编译检查（Maven compile）
- 后端代码风格检查（Checkstyle）
- 前端构建检查（Vite build）
- 前端代码风格检查（Prettier check）

## 6. 项目结构

```text
CampusHub/
├─ backend/                # Spring Boot 后端
├─ frontend/               # Vue 前端
├─ docs/                   # 项目文档
└─ .github/workflows/      # CI 配置
```

完整目录说明见：`docs/project-structure.md`

## 7. 本地开发环境

> **运行方式**：所有服务均在本地原生运行（MySQL、后端、前端），不依赖 Docker 或虚拟机。

### 环境要求

| 组件 | 版本 | 说明 |
|------|------|------|
| MySQL | 8.0+ | 本地安装并运行，默认端口 3306 |
| Java JDK | 17 | 需配置 `JAVA_HOME` 并在 PATH 中 |
| Maven | 3.8+ | 项目自带 Maven Wrapper，无需手动安装 |
| Node.js | 20+ | 需在 PATH 中 |

开发环境配置说明见：`docs/development-setup.md`

### 快速启动（一键脚本）

前提：以上环境已就绪。

```batch
# 首次运行会引导输入 MySQL 密码，之后直接启动前后端
.\start-dev.bat

# 重新初始化数据库（清空数据）
.\start-dev.bat --reset

# 启动并加载种子数据（5 个测试用户，密码均为 Pass123!）
.\start-dev.bat --seed
```

脚本自动完成：检测本地密码配置 → 初始化数据库 → 启动后端（:8080）→ 启动前端（:5173）→ 打开浏览器。

> **密码配置说明**：数据库密码通过 `backend/src/main/resources/application-local.yml` 管理，该文件已被 `.gitignore` 忽略。首次运行 `start-dev.bat` 时会引导你创建，也可手动复制 `application-local.yml.example` 填写密码。仓库中不包含任何密码信息。

### 手动启动

**Step 1 — 配置数据库密码**

```bash
# 复制模板文件
cp backend/src/main/resources/application-local.yml.example \
   backend/src/main/resources/application-local.yml

# 编辑 application-local.yml，将 your_mysql_password_here 替换为本地 MySQL root 密码
```

`application-local.yml` 内容：

```yaml
spring:
  datasource:
    password: 你的密码
```

该文件已被 `.gitignore` 忽略，不会提交到仓库。

**Step 2 — 初始化数据库**

```bash
mysql -u root -p campushub < init-schema.sql
```

**Step 3 — 启动后端**

```bash
cd backend && ./mvnw spring-boot:run
# 种子数据模式（5 个测试用户）
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,seed
```

**Step 4 — 启动前端**（新终端）

```bash
cd frontend && npm install && npm run dev
```

启动后访问：前端 `http://localhost:5173`，后端 `http://localhost:8080`。

## 8. 种子数据 (Seed Data)

激活 `seed` profile 启动时，系统自动写入以下预置数据，便于前后端联调。

### 测试用户

| 学号 | 密码 | 昵称 | 身份 | 信用分 | 等级 | 状态 |
|---|---|---|---|---|---|---|
| 202600201 | Pass123! | PremiumUser | PREMIUM | 95 | HIGH | NORMAL |
| 202600202 | Pass123! | NormalUserA | NORMAL | 80 | MEDIUM | NORMAL |
| 202600203 | Pass123! | NormalUserB | NORMAL | 75 | MEDIUM | NORMAL |
| 202600204 | Pass123! | PoorUser | POOR | 45 | LOW | LOCKED |
| 202600205 | Pass123! | AdminUser | ADMIN | 80 | MEDIUM | NORMAL |

### 预置内容

| 类型 | 数量 | 说明 |
|---|---|---|
| 图片 | 6 张 | 不同比例和颜色的占位图 |
| 资讯 | 15 条 | 覆盖学习资料、校园新闻、活动通知 |
| 需求 | 9 条 | 覆盖跑腿、失物招领、二手交易，状态均为 `OPEN` |
| 订单 | 2 条 | 跨用户配对 |
| 纠纷 | 2 条 | 1 条 OPEN（进行中），1 条 RESOLVED（已和解） |

### 订单与纠纷明细

| 订单 | 需求 | 需求方 | 协助方 | 关联纠纷 |
|---|---|---|---|---|
| order1 | 帮忙代取快递 | PremiumUser | NormalUserA | 纠纷2（RESOLVED 已和解） |
| order2 | 帮忙打扫宿舍卫生 | NormalUserA | NormalUserB | 纠纷1（OPEN 进行中） |

### 前端 Mock 模式

无需后端即可运行前端：

```bash
cd frontend && VITE_USE_MOCK=true npm run dev
```

Mock 数据（`frontend/src/tests/handlers/`）覆盖 auth / content / order / credit / review / dispute / message / interaction / admin 模块，包含用户、资讯、需求、订单、纠纷等预设数据。
