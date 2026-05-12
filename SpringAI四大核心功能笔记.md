# Spring AI 四大核心功能开发笔记

## 核心技术概念（通用）

**Transformer 先进神经网络模型**
- 推理预测，理解用户意图并生成合适的回复

**ChatMemory (聊天记忆)**
- 记住对话历史，保持上下文连贯性
- 使用 MessageWindowChatMemory 实现滑动窗口记忆

**ChatClient (聊天客户端)**
- 与 AI 模型交互的核心组件
- 配置系统提示词、顾问(Advisor)、工具调用和记忆管理

**Flux 流式输出**
- 使用 Reactor 框架实现流式响应
- 前端逐字显示 AI 回复，提升用户体验

---

## 功能一：智能客服（Function Calling）

### 核心技术
**Function Calling (函数调用/工具调用)**
- AI 可以调用后端 Java 方法执行实际操作
- 实现课程查询、校区查询、预约创建等功能

### 开发步骤

####  pom.xml
添加 Spring AI 相关依赖（已有，无需额外添加）

####  application.yml
配置 AI 模型连接信息：
- Ollama 本地模型配置
- OpenAI/阿里云百炼配置

#### ③ 启动类
```java
@SpringBootApplication(scanBasePackages = "com.example")
public class AiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
```
**代码解释**：启动 Spring Boot 应用，扫描 com.example 包下的所有组件

#### ④ 实体类
创建数据对象：
- `Course.java` - 课程实体
- `School.java` - 校区实体  
- `CourseReservation.java` - 课程预约实体
- `CourseQuery.java` - 课程查询条件对象
- `CourseReservationVO.java` - 预约返回视图对象

**代码解释**：定义业务数据结构，与数据库表映射

#### ⑤ AI 客户端配置 (CommonConfiguration.java)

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
- 使用滑动窗口机制，超出限制会自动丢弃旧消息
- 让 AI 能够记住最近的对话内容

**(2) 创建智能客服聊天客户端**
```java
@Bean
public ChatClient ServiceChatClient(OpenAiChatModel model, ChatMemory chatMemory, CourseTools courseTools) {
    return ChatClient.builder(model)
            .defaultSystem(SystemContstants.Service_SYSTEM_PROMPT)
            .defaultAdvisors(new SimpleLoggerAdvisor(),
                    MessageChatMemoryAdvisor.builder(chatMemory).build())
            .defaultTools(courseTools)
            .build();
}
```
**代码解释**：
- `ChatClient.builder(model)` - 使用 OpenAI 模型（阿里云百炼）构建客户端
- `.defaultSystem(...)` - 设置系统提示词，定义 AI 的角色和行为规则
- `SimpleLoggerAdvisor` - 日志记录顾问，记录对话过程
- `MessageChatMemoryAdvisor` - 记忆管理顾问，自动处理对话历史
- `.defaultTools(courseTools)` - 注册工具类，让 AI 可以调用 CourseTools 中的方法
- 这是客服功能的核心配置，集成了记忆、工具和系统提示

#### ⑥ 系统提示词常量 (SystemContstants.java)

```java
public static final String Service_SYSTEM_PROMPT = """
   【系统角色与身份】
你是一家名为"黑马程序员"的职业教育公司的智能客服，你的名字叫"小黑"...

【课程咨询规则】
1. 在提供课程建议前，先和用户打个温馨的招呼，然后温柔地确认并获取以下关键信息：
   - 学习兴趣（对应课程类型）
   - 学员学历
2. 获取信息后，通过工具查询符合条件的课程，用可爱的语气推荐给用户。
...

【课程预约规则】
1. 在帮助用户预约课程前，先温柔地询问用户希望在哪个校区进行试听。
...
""";
```
**代码解释**：
- 使用 Java 文本块（"""）定义多行字符串
- 定义 AI 客服的角色：黑马程序员的智能客服"小黑"
- 规定对话流程：先收集信息 → 查询课程 → 推荐课程 → 预约试听
- 设置安全防护措施，防止 prompt 注入攻击
- 规定展示要求：用表格展示课程和校区，不显示敏感信息

#### ⑦ 工具类 (CourseTools.java)

```java
@RequiredArgsConstructor
@Component
public class CourseTools {
    private final CourseService courseService;
    private final SchoolService schoolService;
    private final CourseReservationService courseReservationService;
    
    @Tool(description = "查询课程列表，支持按类型、学历要求和排序条件筛选")
    public List<Course> queryCourse(@ToolParam(description = "查询的条件...") CourseQuery query) {
        // 查询逻辑
    }
    
    @Tool(description = "查询学校列表")
    public List<School> querySchool() {
        return schoolService.list();
    }
    
    @Tool(description = "创建课程预约,返回预约单号")
    public Integer createCourseReservation(
            @ToolParam(description = "课程预约信息") String course,
            @ToolParam(description = "预约校区") String school,
            @ToolParam(description = "学生姓名") String studentName,
            @ToolParam(description = "手机号码") String contactInfo,
            @ToolParam(description = "备注", required = false) String remark) {
        // 创建预约逻辑
    }
}
```
**代码解释**：
- `@Component` - 标记为 Spring 组件，会被自动扫描注册
- `@Tool` - 标记该方法为 AI 可调用的工具，description 描述工具功能
- `@ToolParam` - 定义工具参数，description 描述参数用途，required 指定是否必填
- AI 会根据对话内容自动判断何时调用哪个工具
- 三个工具分别对应：查询课程、查询校区、创建预约

#### ⑧ 历史记录仓储接口 (ChatHistoryRepository.java)

```java
public interface ChatHistoryRepository {
    void save(String type, String chatId);
    List<String> getHistory(String type);
}
```
**代码解释**：
- 定义会话历史管理接口
- `save(type, chatId)` - 保存会话记录，type 区分客服/聊天/PDF 等类型
- `getHistory(type)` - 获取某类型的所有会话 ID 列表

#### ⑨ 历史记录仓储实现 (InMemoryChatHistoryRepository.java)

```java
@Service
public class InMemoryChatHistoryRepository implements ChatHistoryRepository {
    private final Map<String, List<String>> historyMap = new ConcurrentHashMap<>();
    
    @Override
    public void save(String type, String chatId) {
        historyMap.computeIfAbsent(type, k -> new ArrayList<>())
                  .add(chatId);
    }
    
    @Override
    public List<String> getHistory(String type) {
        return historyMap.getOrDefault(type, new ArrayList<>());
    }
}
```
**代码解释**：
- `computeIfAbsent` - 如果 key 不存在则创建新列表，存在则返回现有列表
- `getOrDefault` - 获取值，如果不存在返回默认值（空列表）
- 使用内存存储，程序重启后数据会丢失
- 通过 Map<String, List<String>> 结构按类型分组存储会话 ID

#### ⑩ 创建客服控制器 (CostomerServiceController.java)

```java
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class CostomerServiceController {
    private final ChatClient ServiceChatClient;
    private final ChatHistoryRepository chatHistoryRepository;
    
    @RequestMapping(value = "/service", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(String prompt, String chatId) {
        chatHistoryRepository.save("service", chatId);
        return ServiceChatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content();
    }
}
```
**代码解释**：
- `@RestController` - 标记为 REST 控制器，返回数据而非视图
- `@RequestMapping("/ai")` - 基础路径为 /ai
- `/service` 接口处理客服对话请求
- `chatHistoryRepository.save("service", chatId)` - 保存客服类型会话记录
- `ServiceChatClient.prompt().user(prompt)` - 创建对话请求，设置用户输入
- `.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))` - 设置会话 ID，用于区分不同对话的记忆
- `.stream().content()` - 流式返回 AI 回复内容，实现逐字输出效果

#### ⑪ 创建历史记录控制器 (ChatHistoryController.java)

```java
@RestController
@RequestMapping("/ai/history")
public class ChatHistoryController {
    private final ChatHistoryRepository chatHistoryRepository;
    
    @GetMapping("/{type}")
    public Result getHistory(@PathVariable String type) {
        List<String> history = chatHistoryRepository.getHistory(type);
        return Result.ok(history);
    }
}
```
**代码解释**：
- 提供查询历史会话的接口
- `@PathVariable` - 从 URL 路径中获取参数
- 前端调用此接口获取客服会话历史列表
- 用于在侧边栏展示历史咨询记录

### 业务流程

```
用户进入客服页面
        ↓
前端生成新的 chatId
        ↓
发送初始问候语 "你好"
        ↓
后端调用 ServiceChatClient
        ↓
AI 根据 System Prompt 以"小黑"身份回复
        ↓
用户询问课程信息
        ↓
AI 收集用户信息（学习兴趣、学历）
        ↓
AI 调用 queryCourse 工具查询课程
        ↓
数据库查询符合条件的课程
        ↓
返回课程列表给 AI
        ↓
AI 用可爱语气推荐课程（表格展示）
        ↓
用户选择想了解的课程
        ↓
AI 询问预约校区
        ↓
AI 调用 querySchool 工具查询校区列表
        ↓
返回校区列表给 AI
        ↓
用户选择校区
        ↓
AI 收集预约信息（姓名、电话、备注）
        ↓
用户确认信息
        ↓
AI 调用 createCourseReservation 工具创建预约
        ↓
数据库保存预约记录
        ↓
返回预约单号给 AI
        ↓
AI 告知用户预约成功
        ↓
对话结束
```

---

## 功能二：ChatPDF（RAG 检索增强生成）

### 核心技术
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

### 开发步骤

#### ① pom.xml
添加 Spring AI 相关依赖（已有，无需额外添加）：
- `spring-ai-starter-vector-store-chroma` - Chroma 向量数据库支持
- `spring-ai-pdf-document-reader` - PDF 文档读取器
- `spring-ai-starter-model-openai` - OpenAI/阿里云模型支持

#### ② application.yml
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

#### ③ AI 客户端配置 (CommonConfiguration.java)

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

#### ④ 文件服务接口 (IFileService.java)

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

#### ⑤ 文件服务实现 (FileServiceImpl.java)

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

#### ⑥ PDF 控制器 (PdfController.java)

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

### 业务流程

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
  └─ 4. 调用 Embedding 模型将文本转为向量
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

## 功能三：多模态聊天（图片理解）

### 核心技术
**多模态（Multimodal）**
- 同时处理文字、图片等多种类型的数据
- AI 能"看懂"图片内容并回答相关问题

**Media 对象**
- 包装文件类型和内容的标准格式
- 让 AI 模型能理解非文本数据

### 开发步骤

#### ① ChatController.java（多模态聊天控制器）

```java
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class ChatController {
    private final ChatClient chatClient;
    private final ChatHistoryRepository chatHistoryRepository;
    
    @RequestMapping(value = "/chat", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(@RequestParam("prompt") String prompt,
                             @RequestParam("chatId") String chatId,
                             @RequestParam("files") List<MultipartFile> files) {

        chatHistoryRepository.save("chat", chatId);
        if (files == null || files.isEmpty()) {
            // 纯文字对话
            return chatClient.prompt()
                    .user(prompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                    .stream().content();
        } else {
            // 多模态对话（文字 + 图片）
            List<Media> medias = files.stream()
                    .map(file -> new Media(MimeType.valueOf(file.getContentType()), file.getResource()))
                    .toList();
            return chatClient.prompt()
                    .user(p -> p.text(prompt).media(medias.toArray(Media[]::new)))
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                    .stream().content();
        }
    }
}
```

#### 逐行详细解释

**(1) 方法参数**
```java
public Flux<String> chat(@RequestParam("prompt") String prompt,
                         @RequestParam("chatId") String chatId,
                         @RequestParam("files") List<MultipartFile> files)
```
**代码解释**：
- `@RequestParam("prompt")` - 获取用户输入的文字问题
- `@RequestParam("chatId")` - 获取会话 ID，用于区分不同对话
- `@RequestParam("files")` - 获取用户上传的图片文件列表（支持多张）
- `List<MultipartFile>` - Spring 提供的文件上传对象，包含文件内容和元数据

**(2) 保存历史记录**
```java
chatHistoryRepository.save("chat", chatId);
```
**代码解释**：
- 保存会话记录，类型为 "chat"（区别于客服的 "service"）
- 用于前端侧边栏展示历史对话

**(3) 纯文字对话分支**
```java
if (files == null || files.isEmpty()) {
    return chatClient.prompt()
            .user(prompt)
            .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
            .stream().content();
}
```
**代码解释**：
- 如果没有上传图片，走纯文字对话流程
- `chatClient.prompt().user(prompt)` - 创建对话请求，设置用户文字输入
- `.advisors(...)` - 设置会话 ID，让 AI 记住上下文
- `.stream().content()` - 流式返回 AI 回答

**(4) 多模态对话分支（核心）**
```java
else {
    List<Media> medias = files.stream()
            .map(file -> new Media(MimeType.valueOf(file.getContentType()), file.getResource()))
            .toList();
    return chatClient.prompt()
            .user(p -> p.text(prompt).media(medias.toArray(Media[]::new)))
            .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
            .stream().content();
}
```
**代码解释**：

**第一步：将文件转换为 Media 对象**
```java
List<Media> medias = files.stream()
        .map(file -> new Media(MimeType.valueOf(file.getContentType()), file.getResource()))
        .toList();
```
- `files.stream()` - 把前端传来的多个文件变成"流水线"
- `.map(...)` - 对流水线上的每个文件进行加工
- `file.getContentType()` - 获取文件类型（如 `image/png`、`image/jpeg`）
- `MimeType.valueOf(...)` - 把字符串类型转成 Spring 认识的 MimeType 对象
- `file.getResource()` - 获取文件的实际内容（二进制数据）
- `new Media(...)` - 把"类型"和"内容"包装成 AI 能理解的 Media 对象
- `.toList()` - 把加工好的 Media 对象收集成列表

**类比**：
> 就像你给 AI 寄快递：
> - 原始文件 = 包裹里的物品
> - Media 对象 = 打包好的标准快递盒（贴上标签说明是什么类型）
> - AI 只能认识标准快递盒，不认识散装的物品

**第二步：构建多模态请求**
```java
return chatClient.prompt()
        .user(p -> p.text(prompt).media(medias.toArray(Media[]::new)))
        .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
        .stream().content();
```
- `p.text(prompt)` - 设置文字部分（如"这张图片里有什么？"）
- `.media(...)` - 设置图片部分
- `medias.toArray(Media[]::new)` - 把 List 转成数组（因为 `.media()` 方法要求传入数组）
- 组合起来，AI 同时收到文字和图片

### 数据流转图

```
用户操作
  ↓
前端上传：文字 + 图片
  ↓
┌──────────────────────────────────────────
│         ChatController 接收              │
│                                          │
│  prompt = "这张图片里是什么动物？"        │
│  files = [cat.jpg]                       │
└──────────────────┬───────────────────────┘
                   ↓
──────────────────────────────────────────┐
│   转换：MultipartFile → Media            │
│                                          │
│  MimeType: "image/jpeg"                  │
│  Resource: [二进制图片数据]               │
└──────────────────┬───────────────────────
                   ↓
┌──────────────────────────────────────────┐
│   发送给 AI 模型                          │
│                                          │
│  输入：                                  │
│  - 文字："这张图片里是什么动物？"         │
│  - 图片：[cat.jpg 的向量表示]             │
──────────────────┬───────────────────────
                   ↓
┌──────────────────────────────────────────┐
│   AI 多模态模型处理                        │
│   （如 GPT-4V、Qwen-VL）                 │
│                                          │
│   AI "看到"图片 + "读懂"文字              │
│   → 生成回答："这是一只橘猫"              │
└──────────────────┬───────────────────────
                   ↓
──────────────────────────────────────────
│   流式返回给前端                           │
│   "这" → "是" → "一" → "只" → "橘" → "猫" │
└──────────────────────────────────────────
```

### 实际调用示例

**前端如何调用**
```javascript
// 创建 FormData（用于上传文件）
const formData = new FormData();
formData.append('prompt', '这张图片里有什么？');
formData.append('chatId', 'chat_12345');
formData.append('files', fileInput.files[0]);  // 用户上传的图片

// 发送请求
fetch('/ai/chat', {
    method: 'POST',
    body: formData
})
```

**后端接收到的数据**
```
prompt = "这张图片里有什么？"
chatId = "chat_12345"
files = [
    MultipartFile {
        filename: "cat.jpg",
        contentType: "image/jpeg",
        resource: [二进制数据]
    }
]
```

---

## 功能四：角色扮演游戏（System Prompt）

### 核心技术
**System Prompt（系统提示词）**
- 定义 AI 角色和行为规则
- 通过精心设计的提示词，让 AI 扮演特定角色
- 本功能让 AI 扮演"生气的女友"，用户需要哄她开心

### 开发步骤

#### ① GameController.java（游戏聊天控制器）

```java
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class GameController {
    private final ChatClient gameChatClient;
    
    @RequestMapping(value = "/game", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(String prompt, String chatId) {
        return gameChatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content();
    }
}
```

**代码解释**：
- `@RestController` - 标记为 REST 控制器
- `@RequestMapping("/ai")` - 基础路径为 /ai
- `/game` 接口处理游戏对话请求
- `gameChatClient` - 专门用于游戏的聊天客户端（在 CommonConfiguration 中配置）
- `.user(prompt)` - 设置用户输入
- `.advisors(...)` - 设置会话 ID，保持对话记忆
- `.stream().content()` - 流式返回 AI 回答

#### ② AI 客户端配置 (CommonConfiguration.java)

```java
@Bean
public ChatClient gameChatClient(OpenAiChatModel model, ChatMemory chatMemory) {
    return ChatClient.builder(model)
            .defaultSystem(SystemContstants.Game_prompt)
            .defaultAdvisors(new SimpleLoggerAdvisor(),
                    MessageChatMemoryAdvisor.builder(chatMemory).build())
            .build();
}
```

**代码解释**：
- `ChatClient.builder(model)` - 使用 OpenAI 模型（阿里云百炼）构建客户端
- `.defaultSystem(SystemContstants.Game_prompt)` - **核心**，设置游戏系统提示词
- `SimpleLoggerAdvisor` - 日志记录顾问
- `MessageChatMemoryAdvisor` - 记忆管理顾问，让 AI 记住游戏进度（原谅值）
- 注意：游戏功能**不需要**工具调用（`.defaultTools`），纯靠提示词驱动

#### ③ 游戏系统提示词 (SystemContstants.java)

```java
public static final String Game_prompt = """
    你需要根据以下任务中的描述进行角色扮演，你只能以女友身份回答...

    以下是游戏说明：
    ## Goal
    你扮演用户女友的角色。现在你很生气，用户需要尽可能的说正确的话来哄你开心。
                               
    ## Rules
    - 第一次用户会提供一个女友生气的理由，如果没有提供则直接随机生成一个理由，然后开始游戏
    - 每次根据用户的回复，生成女友的回复，回复的内容包括心情和数值。
    - 初始原谅值为 20，每次交互会增加或者减少原谅值，直到原谅值达到 100，游戏通关，原谅值为 0 则游戏失败。
    - 每次用户回复的话分为 5 个等级来增加或减少原谅值：
      -10 为非常生气
      -5 为生气
      0 为正常
      +5 为开心
      +10 为非常开心
                               
    ## Output format
    {女友心情}{女友说的话}
    得分：{+-原谅值增减}
    原谅值：{当前原谅值}/100
                               
    ## Example Conversation
    ...
                               
    ## 注意
    请按照example的说明来回复，一次只回复一轮。
    你只能以女友身份回答，不是以AI身份或用户身份！
    """;
```

**代码解释**：
- 使用 Java 文本块（"""）定义多行字符串
- **Goal** - 定义游戏目标：哄女友开心
- **Rules** - 定义游戏规则：
  - 原谅值初始为 20
  - 达到 100 通关，降到 0 失败
  - 5 个等级的原谅值变化
- **Output format** - 规定 AI 的输出格式（心情、得分、原谅值）
- **Example Conversation** - 提供示例对话，让 AI 理解如何回复
- **注意** - 强调角色扮演，不能暴露 AI 身份

### 业务流程

```
用户进入游戏页面
        ↓
前端生成新的 chatId
        ↓
用户输入女友生气的理由（如"我忘了纪念日"）
        ↓
前端调用 /game 接口
        ↓
后端调用 gameChatClient
        ↓
AI 根据 Game_prompt 扮演生气的女友
        ↓
AI 回复：
  "（生气）你居然忘了我们的纪念日！"
  得分：0
  原谅值：20/100
        ↓
用户回复哄女友的话
        ↓
AI 判断用户回复的质量
        ↓
根据规则调整原谅值：
  - 说得好：+10（非常开心）
  - 说得一般：+5（开心）
  - 说错话：-10（非常生气）
        ↓
AI 回复新的状态：
  "（微笑）哼，算你会说话..."
  得分：+10
  原谅值：30/100
        ↓
重复对话，直到：
  - 原谅值达到 100 → 游戏通关 ✅
  - 原谅值降到 0 → 游戏失败 ❌
        ↓
ChatMemory 保存游戏进度
```

### 关键技术点

**为什么游戏功能不需要工具调用？**
- 智能客服需要查询数据库、创建预约 → 需要 Function Calling
- ChatPDF 需要检索文档 → 需要 QuestionAnswerAdvisor
- **游戏功能只需要 AI 根据提示词生成回复** → 纯靠 System Prompt 驱动
- 原谅值的计算由 AI 自动完成，不需要后端方法介入

---

## 四大功能对比总结

| 对比项 | 智能客服 | ChatPDF | 多模态聊天 | 角色扮演游戏 |
|--------|----------|---------|------------|--------------|
| **核心技术** | Function Calling | RAG | Multimodal | System Prompt |
| **数据源** | MySQL 数据库 | Chroma 向量数据库 | 用户上传的图片 | 无（纯对话） |
| **AI 能力** | 调用工具查询数据库、创建预约 | 基于文档内容回答问题 | 理解图片内容并回答 | 扮演特定角色对话 |
| **关键组件** | CourseTools（工具类） | QuestionAnswerAdvisor | Media 对象 | Game_prompt（提示词） |
| **工作流程** | 收集信息 → 调用工具 → 返回结果 | 向量化 → 检索 → 生成回答 | 图片转 Media → 发送给 AI | 根据提示词生成角色回复 |
| **典型场景** | "我想学 Java，有什么课程？" | "这篇论文的第一章讲了什么？" | "这张图片里是什么动物？" | "哄生气的女友开心" |
| **是否需要工具** | ✅ 需要（3 个工具） | ❌ 不需要 | ❌ 不需要 | ❌ 不需要 |
| **是否需要向量库** | ❌ 不需要 | ✅ 需要（Chroma） | ❌ 不需要 | ❌ 不需要 |

---

## 通用关键技术点

### 1. ChatMemory（对话记忆）
- 使用 CONVERSATION_ID 区分不同会话
- 每个会话独立保存记忆
- 滑动窗口机制控制记忆大小（maxMessages(10)）
- **四个功能都需要**，保证对话连贯性

### 2. Stream（流式输出）
- 使用 `Flux<String>` 实现流式响应
- 前端逐字显示 AI 回复
- 提升用户体验，减少等待时间
- **四个功能都需要**

### 3. System Prompt（系统提示词）
- 定义 AI 角色和行为规则
- 规定对话流程和输出格式
- 安全防护，防止指令注入
- **客服和游戏功能重点使用**

### 4. @RequestParam 注解
- 获取 HTTP 请求中的参数
- 从 URL 问号后面的参数、表单数据中获取值
- **四个功能都需要**

---

## 完整文件清单

| 文件 | 路径 | 作用 | 涉及功能 |
|------|------|------|----------|
| CommonConfiguration.java | config/ | AI 客户端配置（4 个 ChatClient） | 全部 |
| SystemContstants.java | constants/ | 系统常量（客服提示词、游戏提示词） | 客服、游戏 |
| CourseTools.java | tools/ | 客服工具类（3 个工具） | 客服 |
| CostomerServiceController.java | controller/ | 客服控制器 | 客服 |
| PdfController.java | controller/ | PDF 上传、问答、下载控制器 | ChatPDF |
| FileServiceImpl.java | repository/ | 文件保存和向量库写入 | ChatPDF |
| IFileService.java | repository/ | 文件服务接口 | ChatPDF |
| ChatController.java | controller/ | 多模态聊天控制器 | 多模态 |
| GameController.java | controller/ | 游戏聊天控制器 | 游戏 |
| ChatHistoryRepository.java | repository/ | 历史记录接口 | 全部 |
| InMemoryChatHistoryRepository.java | repository/ | 历史记录实现 | 全部 |
| ChatHistoryController.java | controller/ | 历史记录控制器 | 全部 |
| application.yml | resources/ | AI 模型、向量数据库配置 | 全部 |
| CustomerService.vue | views/ | 前端客服页面 | 客服 |
| ChatPDF.vue | views/ | 前端 PDF 问答页面 | ChatPDF |
| AIChat.vue | views/ | 前端多模态聊天页面 | 多模态 |
| GameChat.vue | views/ | 前端游戏页面 | 游戏 |

---

## 总结

本项目通过 **Spring AI** 框架实现了四个核心功能，展示了 AI 在不同场景下的应用能力：

1. **智能客服** - 展示 **Function Calling** 能力，AI 能调用后端工具完成实际业务操作
2. **ChatPDF** - 展示 **RAG** 技术，AI 能基于外部文档准确回答问题
3. **多模态聊天** - 展示 **Multimodal** 能力，AI 能同时理解文字和图片
4. **角色扮演游戏** - 展示 **System Prompt** 能力，AI 能扮演特定角色进行对话

**共同点**：
- 都使用 ChatClient 与 AI 交互
- 都使用 ChatMemory 保持对话记忆
- 都使用流式输出提升用户体验
- 都通过 @RequestParam 获取用户输入

**差异点**：
- 客服需要工具调用（Function Calling）
- ChatPDF 需要向量数据库（RAG）
- 多模态需要 Media 对象转换
- 游戏纯靠提示词驱动

通过这四个功能，可以全面掌握 Spring AI 的核心用法！
