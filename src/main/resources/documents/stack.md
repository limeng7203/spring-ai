# 技术栈与模块说明

- 后端框架：Spring Boot 3.2
- AI 框架：Spring AI + 阿里云百炼（qwen-turbo）
- 向量检索：SimpleVectorStore + EmbeddingModel
- 文档处理：TokenTextSplitter 自动切分

## API 列表

- `/ai/chat`：普通问答
- `/ai/stream`：流式问答
- `/ai/chat/memory`：多轮记忆
- `/ai/rag`：RAG 知识库问答
