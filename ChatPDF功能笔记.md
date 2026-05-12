# ChatPDF 功能开发笔记

## 核心技术概念

**Transformer 先进神经网络模型**
- 推理预测，理解问题并生成答案

**ChatMemory (聊天记忆)**
- 记住对话历史，保持上下文连贯性
- 使用 MessageWindowChatMemory 实现滑动窗口记忆

**ChatClient (聊天客户端)**
- 与 AI 模型交互的核心组件
- 配置系统提示词、顾问(Advisor)和向量检索

**QuestionAnswerAdvisor (问答顾问)**
- 专门用于 RAG（检索增强生成）场景
- 自动从向量数据库中检索相关文档片段
- 将检索到的内容作为上下文提供给 AI

**VectorStore (向量数据库)**
- 存储文档的向量表示（Embedding）
- 支持语义相似度检索
- 本项目使用 Chroma 向量数据库

**Embedding (嵌入)**
- 将文本转换为高维向量
- 相似内容的向量在空间中距离更近
- 使用阿里云百炼的 text-embedding-v4 模型

---

## 开发步骤

### ① pom.xml
添加 Spring AI 相关依赖（已有，无需额外添加）：
- `spring-ai-starter-vector-store-chroma` - Chroma 向量数据库支持
- `spring-ai-pdf-document-reader` - PDF 文档读取器
- `spring-ai-starter-model-openai` - OpenAI/阿里云模型支持

### ② application.yml
配置 AI 模型和向量数据库：
```yaml
spring:
  ai:
    # OpenAI 配置（阿里云百炼 DashScope）
    openai:
      base-url: https://dashscope.aliyuncs.com/compatible-mode
      api-key: ${DASHSCOPE_API_KEY}
      embedding:
        options:
          model: text-embedding-v4
    
    # Chroma 向量数据库配置
    vectorstore:
      chroma:
        client:
          host: http://localhost
          port: 8000
        initialize-schema: true
        collection-name: course_documents
```
**代码解释**：
- 配置阿里云百炼的 Embedding 模型，用于将 PDF 文本转换为向量
- 配置 Chroma 向量数据库连接地址（localhost:8000）
- `initialize-schema: true` 表示自动初始化数据库表结构
- `collection-name` 定义存储集合的名称

### ③ 启动类
```java
@SpringBootApplication(scanBasePackages = "com.example")
public class AiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
```
**代码解释**：启动 Spring Boot 应用，扫描 com.example 包下的所有组件

### ④ AI 客户端配置 (CommonConfiguration.java)

**(1) 创建聊天记忆**
```java
@Bean
public ChatMemory chatMemory() {
    return MessageWindowChatMemory.builder()
            .maxMessages(10)
            .build();
}
```
**代码解释**：
- 创建消息窗口聊天记忆对象
- maxMessages(10) 表示保留最近 10 条消息
- 让 AI 能够记住与 PDF 对话的历史记录

**(2) 创建 PDF 聊天客户端**
```java
@Bean
public ChatClient pdfChatClient(OpenAiChatModel model, ChatMemory chatMemory, VectorStore vectorStore) {
    return ChatClient.builder(model)
            .defaultSystem("请根据上下文内容，回答问题，遇到没有的上下文内容不要随意编造")
            .defaultAdvisors(
                    new SimpleLoggerAdvisor(),
                    MessageChatMemoryAdvisor.builder(chatMemory).build(),
                    QuestionAnswerAdvisor.builder(vectorStore)
                            .searchRequest(SearchRequest.builder()
                                    .similarityThreshold(0.5)
                                    .topK(5)
                                    .build())
                            .build()
            )
            .build();
}
```
**代码解释**：
- `ChatClient.builder(model)` - 使用 OpenAI 模型（阿里云百炼）构建客户端
- `.defaultSystem(...)` - 设置系统提示词，要求 AI 基于上下文回答，不编造内容
- `SimpleLoggerAdvisor` - 日志记录顾问，记录对话过程
- `MessageChatMemoryAdvisor` - 记忆管理顾问，自动处理对话历史
- `QuestionAnswerAdvisor` - **核心组件**，负责从向量数据库检索相关文档
  - `similarityThreshold(0.5)` - 相似度阈值，低于此值的结果会被过滤
  - `topK(5)` - 返回最相关的 5 个文档片段
- 这是 PDF 问答功能的核心配置，集成了 RAG 技术

###  文件服务接口 (IFileService.java)

```java
public interface IFileService {
    boolean save(String chatId, Resource resource);
    Resource getFile(String chatId);
}
```
**代码解释**：
- 定义文件服务接口
- `save(chatId, resource)` - 保存 PDF 文件并写入向量库
- `getFile(chatId)` - 根据会话 ID 获取 PDF 文件

### ⑥ 文件服务实现 (FileServiceImpl.java)

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements IFileService {

    private final VectorStore vectorStore;
    private final Properties chatFiles = new Properties();

    @Override
    public boolean save(String chatId, Resource resource) {
        // 1.保存到本地磁盘
        String filename = resource.getFilename();
        File target = new File(Objects.requireNonNull(filename));
        if (!target.exists()) {
            try {
                Files.copy(resource.getInputStream(), target.toPath());
            } catch (IOException e) {
                log.error("Failed to save PDF resource.", e);
                return false;
            }
        }
        // 2.保存映射关系
        chatFiles.put(chatId, filename);
        // 3.写入向量库
        writeToVectorStore(resource, chatId);
        return true;
    }

    @Override
    public Resource getFile(String chatId) {
        return new FileSystemResource(chatFiles.getProperty(chatId));
    }

    private void writeToVectorStore(Resource resource, String chatId) {
        // 1.创建PDF的读取器
        PagePdfDocumentReader reader = new PagePdfDocumentReader(
                resource,
                PdfDocumentReaderConfig.builder()
                        .withPageExtractedTextFormatter(ExtractedTextFormatter.defaults())
                        .withPagesPerDocument(1)
                        .build()
        );
        // 2.读取PDF文档，拆分为Document
        List<Document> documents = reader.read();
        documents.forEach(document -> document.getMetadata().put("chat_id", chatId));
        // 3.写入向量库
        vectorStore.add(documents);
    }
}
```
**代码解释**：
- `@RequiredArgsConstructor` - 自动生成构造器，注入 VectorStore
- `Properties chatFiles` - 保存 chatId 和文件名的映射关系（类似 Map）
- **save 方法三步走**：
  1. 将 PDF 文件保存到本地磁盘
  2. 保存 chatId 与文件名的对应关系，方便后续查询
  3. 调用 `writeToVectorStore` 将 PDF 内容写入向量数据库
- **writeToVectorStore 方法详解**：
  - `PagePdfDocumentReader` - PDF 读取器，逐页读取 PDF 内容
  - `withPagesPerDocument(1)` - 每一页作为一个独立的 Document
  - `documents.forEach(...)` - 为每个文档添加 chat_id 元数据，用于后续过滤
  - `vectorStore.add(documents)` - 将文档转换为向量并存入 Chroma 数据库
  - **这个过程会自动调用 Embedding 模型，将文本转为向量**

### ⑦ PDF 控制器 (PdfController.java)

**(1) 类定义**
```java
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai/pdf")
public class PdfController {

    private final IFileService fileService;
    private final ChatClient pdfChatClient;
    private VectorStore vectorStore;
    private final ChatHistoryRepository chatHistoryRepository;
}
```
**代码解释**：
- `@RestController` - 标记为 REST 控制器
- `@RequestMapping("/ai/pdf")` - 基础路径为 /ai/pdf
- 注入文件服务、聊天客户端、向量数据库、历史记录仓储

**(2) 上传 PDF 接口**
```java
@RequestMapping("/upload/{chatId}")
public Result uploadPdf(@PathVariable String chatId, @RequestParam("file") MultipartFile file) {
    try {
        // 1. 校验文件是否为PDF格式
        if (!Objects.equals(file.getContentType(), "application/pdf")) {
            return Result.fail("只能上传PDF文件！");
        }
        // 2.保存文件
        boolean success = fileService.save(chatId, file.getResource());
        if(! success) {
            return Result.fail("保存文件失败！");
        }
        return Result.ok();
    } catch (Exception e) {
        log.error("Failed to upload PDF.", e);
        return Result.fail("上传文件失败！" + e.getMessage());
    }
}
```
**代码解释**：
- `/upload/{chatId}` - 接收 chatId 作为路径参数
- `@RequestParam("file")` - 接收上传的文件
- 校验文件类型必须是 PDF
- 调用 `fileService.save()` 保存文件并写入向量库
- 返回操作结果

**(3) PDF 问答接口**
```java
@RequestMapping(value = "/chat", produces = "text/html;charset=UTF-8")
public Flux<String> chat(String prompt, String chatId) {
    try {
        Resource file = fileService.getFile(chatId);
        if (!file.exists()){
            return Flux.just("请上传PDF文件！");
        }
        chatHistoryRepository.save("chat", chatId);
        return pdfChatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(a -> a.param(QuestionAnswerAdvisor.FILTER_EXPRESSION, 
                        "file_name=='" + file.getFilename() + "'"))
                .stream()
                .content();
    } catch (Exception e) {
        log.error("Chat error for chatId: {}. Error: {}", chatId, e.getMessage());
        return Flux.just("抱歉，PDF问答功能暂时不可用。请确保 Chroma 向量数据库服务已启动。");
    }
}
```
**代码解释**：
- `/chat` - 处理 PDF 问答请求
- `fileService.getFile(chatId)` - 获取当前会话的 PDF 文件
- 检查文件是否存在，不存在则提示上传
- `chatHistoryRepository.save("chat", chatId)` - 保存会话记录
- **核心调用链**：
  - `.user(prompt)` - 设置用户问题
  - `.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))` - 设置会话 ID，区分不同对话的记忆
  - `.advisors(a -> a.param(QuestionAnswerAdvisor.FILTER_EXPRESSION, "file_name=='文件名'"))` - **关键过滤**，只检索当前 PDF 的内容，避免混淆不同文档
  - `.stream().content()` - 流式返回 AI 回答
- **QuestionAnswerAdvisor 的工作流程**：
  1. 将用户问题转换为向量（使用 Embedding 模型）
  2. 在向量数据库中搜索最相关的文档片段
  3. 应用 filter_expression 过滤，只保留当前文件的文档
  4. 将检索到的内容作为上下文提供给 AI
  5. AI 基于上下文生成回答

**(4) 文件下载接口**
```java
@GetMapping("/file/{chatId}")
public ResponseEntity<Resource> download(@PathVariable("chatId") String chatId) throws IOException {
    // 1.读取文件
    Resource resource = fileService.getFile(chatId);
    if (!resource.exists()) {
        return ResponseEntity.notFound().build();
    }
    // 2.文件名编码，写入响应头
    String filename = URLEncoder.encode(
            Objects.requireNonNull(resource.getFilename()), 
            StandardCharsets.UTF_8);
    // 3.返回文件
    return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
            .body(resource);
}
```
**代码解释**：
- `/file/{chatId}` - 下载指定会话的 PDF 文件
- 检查文件是否存在
- `URLEncoder.encode(...)` - 对文件名进行 URL 编码，防止中文乱码
- 设置响应头，触发浏览器下载
- 返回文件内容

###  历史记录仓储 (复用)
使用与智能客服相同的历史记录管理：
- `ChatHistoryRepository` - 接口定义
- `InMemoryChatHistoryRepository` - 内存实现

---

## 业务流程

```
用户进入 ChatPDF 页面
        ↓
前端生成新的 chatId
        ↓
用户选择 PDF 文件上传
        ↓
前端调用 /upload/{chatId} 接口
        ↓
后端校验文件格式（必须为 PDF）
        ↓
FileServiceImpl.save() 执行：
  ├─ 1. 保存 PDF 到本地磁盘
  ├─ 2. 保存 chatId 与文件名映射
  └─ 3. 调用 writeToVectorStore()
        ↓
writeToVectorStore() 执行：
  ├─ 1. PagePdfDocumentReader 读取 PDF
  ├─ 2. 逐页拆分为 Document 对象
  ├─ 3. 为每个 Document 添加 chat_id 元数据
  ─ 4. 调用 Embedding 模型将文本转为向量
        ↓
向量存入 Chroma 数据库
        ↓
返回上传成功给前端
        ↓
前端显示 PDF 预览
        ↓
用户在聊天框输入问题
        ↓
前端调用 /chat 接口（携带 prompt 和 chatId）
        ↓
后端检查 PDF 文件是否存在
        ↓
QuestionAnswerAdvisor 执行 RAG 流程：
  ├─ 1. 将用户问题转换为向量
  ├─ 2. 在 Chroma 中检索相似文档片段
  ├─ 3. 应用 FILTER_EXPRESSION 过滤当前文件
  ├─ 4. 返回 Top 5 相关片段
  └─ 5. 将片段作为上下文提供给 AI
        ↓
AI 基于上下文生成回答
        ↓
流式返回回答给前端
        ↓
前端逐字显示 AI 回答
        ↓
用户继续提问（循环）
        ↓
ChatMemory 保存对话历史
```

---

## 关键技术点总结

### 1. RAG（检索增强生成）
- **核心思想**：先检索相关文档，再让 AI 基于文档回答
- **解决痛点**：避免 AI 编造内容，提高回答准确性
- **实现方式**：QuestionAnswerAdvisor 自动完成检索和上下文拼接

### 2. Embedding（文本向量化）
- 将文本转换为高维向量（如 1024 维）
- 语义相似的文本向量距离更近
- 使用阿里云百炼的 text-embedding-v4 模型

### 3. VectorStore（向量数据库）
- Chroma 轻量级向量数据库
- 支持相似度检索（余弦相似度）
- 支持元数据过滤（filter_expression）

### 4. PDF 文档处理
- `PagePdfDocumentReader` - 逐页读取 PDF
- `withPagesPerDocument(1)` - 每页作为独立文档
- 保留原文档结构，便于精确定位

### 5. 过滤器表达式（Filter Expression）
- `file_name=='文件名'` - 只检索指定文件的内容
- 避免不同 PDF 的内容混淆
- 支持更复杂的查询条件

### 6. 流式输出（Streaming）
- 使用 `Flux<String>` 实现流式响应
- 前端逐字显示，提升用户体验
- 减少首字等待时间

---

## 完整调用链路示例

```
用户问："第一章讲了什么？"
        ↓
1. Embedding 模型将问题转为向量
        ↓
2. 在 Chroma 中搜索相似向量
   找到第 1-5 页的内容（相似度 0.85, 0.82, 0.78...）
        ↓
3. 应用过滤：file_name=='毕业论文.pdf'
        ↓
4. 返回 Top 5 文档片段：
   - 片段1：第一章 绪论...
   - 片段2：1.1 研究背景...
   - 片段3：1.2 研究意义...
   - 片段4：...
   - 片段5：...
        ↓
5. 拼接上下文：
   "请根据以下内容回答问题：
    [片段1][片段2][片段3][片段4][片段5]
    问题：第一章讲了什么？"
        ↓
6. AI 生成回答：
   "第一章主要讲述了绪论部分，包括研究背景、研究意义..."
        ↓
7. 流式返回给前端
```

---

## 文件清单

| 文件 | 路径 | 作用 |
|------|------|------|
| CommonConfiguration.java | config/ | AI 客户端配置（pdfChatClient） |
| PdfController.java | controller/ | PDF 上传、问答、下载控制器 |
| FileServiceImpl.java | repository/ | 文件保存和向量库写入 |
| IFileService.java | repository/ | 文件服务接口 |
| application.yml | resources/ | Chroma 和 Embedding 配置 |
| ChatPDF.vue | views/ | 前端 PDF 问答页面 |
| PDFViewer.vue | components/ | PDF 预览组件 |
| pdfStorage.js | utils/ | PDF 文件存储工具 |

---

## RAG 工作原理图解

```
┌─────────────┐
│  用户提问    │
│ "第一章内容" │
└──────┬──────┘
       │
       ▼
┌──────────────────────┐
│  Embedding 模型       │
│  文本 → 向量 [0.1,...]│
└──────┬───────────────┘
       │
       ▼
┌──────────────────────────────┐
│  Chroma 向量数据库            │
│  ┌──────┐ ┌──────┐ ┌──────┐ │
│  │Doc1  │ │Doc2  │ │Doc3  │ │
│  │向量  │ │向量  │ │向量  │ │
│  └──────┘ └──────┘ └──────┘ │
│  相似度检索：找最近的向量      │
└──────┬───────────────────────┘
       │
       ▼
┌──────────────────────┐
│  检索结果（Top 5）     │
│  [相关内容片段]        │
└─────────────────────┘
       │
       ▼
┌──────────────────────────────────┐
│  拼接 Prompt                      │
│  "根据以下内容回答：              │
│   [片段1][片段2][片段3]           │
│   问题：第一章内容"               │
└──────┬───────────────────────────┘
       │
       ▼
┌──────────────────────┐
│  AI 模型（Qwen）      │
│  生成回答             │
└──────┬───────────────┘
       │
       ▼
┌──────────────────────┐
│  流式返回给用户        │
│  "第一章主要讲述了..."│
└──────────────────────
```

---

## 与智能客服的区别

| 对比项 | 智能客服 | ChatPDF |
|--------|----------|---------|
| 核心技术 | Function Calling（函数调用） | RAG（检索增强生成） |
| 数据源 | MySQL 数据库（课程、校区） | Chroma 向量数据库（PDF内容） |
| AI 能力 | 调用工具查询数据库、创建预约 | 基于文档内容回答问题 |
| 关键组件 | CourseTools（工具类） | QuestionAnswerAdvisor（问答顾问） |
| 工作流程 | 收集信息 → 调用工具 → 返回结果 | 向量化 → 检索 → 生成回答 |
| 典型场景 | "我想学 Java，有什么课程？" | "这篇论文的第一章讲了什么？" |

---

**备注**：ChatPDF 功能的核心是 **RAG 技术 + 向量数据库**，让 AI 能够"阅读"PDF 文档并基于文档内容准确回答问题，避免了 AI 编造内容的问题。
