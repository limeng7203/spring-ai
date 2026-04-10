# spring-ai-enterprise-demo

`spring-ai-enterprise-demo` 是一个可直接部署的 Spring AI 企业级示例项目，基于 `Spring Boot 3.2 + JDK17 + 阿里云百炼 qwen-turbo`，覆盖聊天、流式、多轮记忆、RAG、结构化输出、向量接口、函数调用、内容审核、提示词模板等核心能力。

## 项目介绍

- **后端包名**：`com.ai.enterprise`
- **纯云模型**：仅依赖阿里云百炼，不依赖本地 Ollama
- **前端集成**：根目录 `frontend`，HTML+CSS+JavaScript+jQuery
- **部署方式**：本地 Maven 启动 + Docker Compose 一键部署
- **工程目标**：适合学习企业真实落地流程与二次开发

## 功能列表

1. 基础对话：`GET /ai/chat`
2. 流式SSE：`GET /ai/stream`
3. 多轮记忆：`GET /ai/chat/memory`
4. RAG问答：`GET /ai/rag`
5. 结构化输出：`GET /ai/structured`
6. 文本向量：`POST /ai/embedding`
7. 函数调用：`GET /ai/function`
8. 内容审核：`POST /ai/moderation`
9. 提示词模板：`GET /ai/prompt`
10. 文档上传入库：`POST /ai/rag/upload`

## 项目结构

```text
spring-ai-enterprise-demo
├─ src/main/java/com/ai/enterprise
│  ├─ controller
│  ├─ service
│  ├─ service/impl
│  ├─ config
│  ├─ util
│  └─ vo
├─ src/main/resources
│  ├─ application.yml
│  └─ documents
├─ frontend
│  ├─ index.html
│  └─ nginx.conf
├─ Dockerfile
├─ docker-compose.yml
└─ README.md
```

## 快速启动（本地）

### 1. 环境准备

- JDK 17
- Maven 3.9+

### 2. 配置 API Key

编辑 `src/main/resources/application.yml`，填写：

```yaml
spring:
  ai:
    dashscope:
      api-key: your-dashscope-api-key
```

### 3. 启动后端

```bash
mvn spring-boot:run
```

### 4. 启动前端

前端在根目录 `frontend/index.html`。开发环境建议直接用轻量静态服务启动：

```bash
cd frontend
python -m http.server 3000
```

浏览器访问：`http://localhost:3000`

## Docker 一键部署

### 1. 打包后端

```bash
mvn clean package -DskipTests
```

### 2. 修改环境变量（可选）

在 `docker-compose.yml` 中设置：

- `SPRING_AI_DASHSCOPE_API_KEY`
- `RAG_UPLOAD_DIR`

### 3. 启动容器

```bash
docker compose up -d --build
```

### 4. 访问地址

- 前端页面：`http://localhost`
- 后端接口：`http://localhost:8080`

## 接口说明（核心示例）

- `GET /ai/chat?message=你好`
- `GET /ai/stream?message=请流式回答`
- `GET /ai/chat/memory?sessionId=u1&message=记住我`
- `GET /ai/rag?question=项目技术栈是什么`
- `GET /ai/structured?message=请输出项目风险分析`
- `POST /ai/embedding`，Body：`{"text":"需要向量化的文本"}`
- `GET /ai/function?question=查询北京天气`
- `POST /ai/moderation`，Body：`{"text":"待审核文本"}`
- `GET /ai/prompt?role=interviewer&message=请面试我`
- `POST /ai/rag/upload`（multipart，参数名：`files`）

## 如何放文档用于 RAG

支持两种方式：

1. 将 `txt/md` 文件放入 `src/main/resources/documents`，重启后自动加载
2. 调用 `/ai/rag/upload` 上传文档，实时入库

生产建议将 `app.rag.upload-dir` 指向持久化挂载目录，如 `/data/rag-documents`。

## 效果展示

前端页面已支持：

- 左侧功能导航
- 中间聊天窗口（支持流式输出与历史消息）
- 右侧文档上传区（用于 RAG）
- 底部输入框 + 回车发送

可直接作为学习和求职展示项目使用。
