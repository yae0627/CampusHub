# frontend

Vue 3 + Vite 前端项目，支持 MSW Mock 模式和 MySQL 后端联调模式。

## 环境要求

- Node.js `^20.19.0 || >=22.12.0`
- 后端 Spring Boot 服务（仅联调模式需要）
- MySQL 8.0+（仅联调模式需要）

## 快速开始

```sh
npm install
```

---

## 启动模式

### 方式一：MSW Mock 模式（前端独立开发）

不依赖后端和数据库，所有 API 请求由 MSW 在浏览器中拦截并返回模拟数据。

```sh
# 启动（Linux / macOS）
VITE_USE_MOCK=true npm run dev

# 启动（Windows PowerShell）
$env:VITE_USE_MOCK="true"; npm run dev

# 启动（Windows CMD）
set VITE_USE_MOCK=true && npm run dev
```

启动后访问 `http://localhost:5173`，所有 `/api/*` 请求由浏览器 Service Worker 拦截。

---

### 方式二：后端联调模式

连接真实 MySQL 数据库，前端通过 Vite 代理将 `/api` 请求转发到后端 `localhost:8080`。

#### 前置准备

```bash
# 1. 初始化 MySQL 数据库（在项目根目录执行）
mysql -u root -p campushub < init-schema.sql

# 2. 启动后端
cd backend && mvn spring-boot:run
```

#### 启动前端

```bash
# 普通启动即可，不设置 VITE_USE_MOCK（默认不启用 MSW）
npm run dev
```

启动后访问 `http://localhost:5173`，请求链路：

```
浏览器 :5173 → Vite 代理 → 后端 :8080 → MySQL campushub
```

---

## 两种模式对比

| | MSW Mock 模式 | 后端联调模式 |
|---|---|---|
| 命令 | `VITE_USE_MOCK=true npm run dev` | `npm run dev` |
| 需要后端 | 否 | 是 |
| 需要 MySQL | 否 | 是 |
| 数据持久化 | 否（刷新即重置） | 是 |
| 适用场景 | 前端独立开发、UI 调试 | 前后端联调、全流程验证 |

---

## 项目结构

```
src/
├── main.js              # 入口，根据 VITE_USE_MOCK 决定是否启动 MSW
├── services/            # API 请求层（httpClient + 各模块 API）
├── composables/         # 组合式 API（业务逻辑）
├── views/               # 页面视图
├── components/          # 通用组件
├── router/              # 路由配置
└── tests/               # MSW mock 配置
    ├── browser.js       # Service Worker 注册
    └── handlers/        # 各模块 mock 处理器
```

## 自定义配置

See [Vite Configuration Reference](https://vite.dev/config/).

### Compile and Hot-Reload for Development

```sh
npm run dev
```

### Compile and Minify for Production

```sh
npm run build
```
