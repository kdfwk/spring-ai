# Spring AI 全栈示例（Vue + Spring Boot）

面向面试官与协作者：本仓库为 **前端 Vue（Vite）** + **后端 Spring Boot 3 + Spring AI**（对话、PDF、客服等），依赖 **MySQL**、**Chroma** 向量库，以及 **阿里云 DashScope（OpenAI 兼容）** API Key；可选本地 **Ollama**。

## 本地运行（开发）

### 1. 准备依赖服务

- MySQL：创建数据库 `znkf`（或改环境变量 `MYSQL_DATABASE`）
- Chroma：默认 `http://localhost:8000`
- 环境变量 **`DASHSCOPE_API_KEY`**（百炼）
- 可选：Ollama 本地模型（默认 `http://localhost:11434`）

### 2. 后端 `ai/`

```bash
cd ai
# Windows PowerShell 示例
$env:DASHSCOPE_API_KEY="你的Key"
$env:MYSQL_PASSWORD="你的数据库密码"
mvn spring-boot:run
```

若不想在命令行里写密码，可复制 `src/main/resources/application-local.example.yml` 为同目录下的 **`application-local.yml`**（已在 `.gitignore` 中），填写数据库密码后使用：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

### 3. 前端 `spring-ai-protal/`

```bash
cd spring-ai-protal
npm install
npm run dev
```

浏览器访问 Vite 提示的地址（一般为 `http://localhost:5173`）。默认通过 `VITE_API_BASE_URL` 请求 `http://localhost:8080`；若后端端口或域名不同，复制 `.env.example` 为 `.env` 并修改 `VITE_API_BASE_URL`。

---

## 上传到 GitHub（给面试官看代码）

1. 在 GitHub 新建空仓库（不要勾选自动添加 README，避免首次推送冲突），例如：`https://github.com/kdfwk/spring-ai`
2. 在本项目根目录执行（将仓库地址换成你的）：

```bash
git init -b main
git add .
git commit -m "Initial commit: Spring AI demo"
git remote add origin https://github.com/kdfwk/spring-ai.git
git push -u origin main
```

首次 `git push` 时，GitHub 已不支持账号密码，请使用 **HTTPS + Personal Access Token（PAT）** 或 **SSH 密钥**。官方说明：<https://docs.github.com/zh/authentication>

**切勿**将真实 API Key、数据库密码提交进仓库；本仓库已改为环境变量与可选的 `application-local.yml`。

---

## 让别人用手机「打开网址就能用」

这需要 **公网可访问的后端**（以及公网上的 MySQL、Chroma，或与后端同网络的托管服务），不能只靠「只部署前端静态页」完成，因为接口与流式响应都在 Spring 上。

### 方案 A：正式部署（适合长期演示）

常见组合：

- 前端：Vercel / Netlify（构建命令 `npm run build`，输出目录 `dist`），在平台环境变量里设置 **`VITE_API_BASE_URL`** 为你的后端 HTTPS 地址。
- 后端：云主机（阿里云/腾讯云 ECS）、Railway、Render 等运行 JAR；云上安装或托管 MySQL、Chroma；设置环境变量 **`DASHSCOPE_API_KEY`**、`MYSQL_*`、`CHROMA_*` 等。
- 在后端或网关配置 **`CORS_ORIGIN_PATTERNS`**（与 `application.yml` 中 `app.cors.origin-patterns` 一致），包含你的前端域名，例如：  
  `https://你的前端.vercel.app,https://*.vercel.app`

### 方案 B：快速给面试官看手机演示（临时链接）

在你本机已能完整跑通的前提下，使用 **内网穿透**（如 ngrok、cpolar 等）把 **`http://localhost:8080`** 映射成公网 HTTPS 地址；手机访问该地址即可调后端。注意：链接随工具变化，且需你电脑保持开机与服务运行，不适合作为长期产品地址。

---

## 环境变量一览（后端）

| 变量 | 说明 |
|------|------|
| `DASHSCOPE_API_KEY` | 阿里云百炼（必填，用于对话/向量等） |
| `MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_DATABASE` / `MYSQL_USERNAME` / `MYSQL_PASSWORD` | MySQL |
| `CHROMA_HOST` / `CHROMA_PORT` | Chroma |
| `OLLAMA_BASE_URL` | 本地或远程 Ollama |
| `CORS_ORIGIN_PATTERNS` | 逗号分隔的 CORS 来源模式，需包含前端地址 |

前端构建：`VITE_API_BASE_URL` 指向后端根 URL（无末尾斜杠）。
