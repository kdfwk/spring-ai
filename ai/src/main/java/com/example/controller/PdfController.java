package com.example.controller;

import com.example.entity.vo.Result;
import com.example.repository.ChatHistoryRepository;
import com.example.repository.FileServiceImpl;
import com.example.repository.IFileService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai/pdf")
public class PdfController {

    private final IFileService fileService;
    private final ChatClient pdfChatClient;
    private VectorStore vectorStore;
     private final ChatHistoryRepository chatHistoryRepository;
    @RequestMapping(value = "/chat", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(String prompt,String chatId) {
        try {
            Resource file = fileService.getFile(chatId);
            if (!file.exists()){
                return Flux.just("请上传PDF文件！");
            }
            chatHistoryRepository.save("chat",chatId);
            return pdfChatClient.prompt().user(prompt)
                    .advisors(a->a.param(ChatMemory.CONVERSATION_ID,chatId))
                    .advisors(a->a.param(QuestionAnswerAdvisor.FILTER_EXPRESSION,"file_name=='"+file.getFilename()+"'"))
                    .stream().content();
        } catch (Exception e) {
            log.error("Chat error for chatId: {}. Error: {}", chatId, e.getMessage());
            return Flux.just("抱歉，PDF问答功能暂时不可用。请确保 Chroma 向量数据库服务已启动。");
        }
    }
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

    /**
     * 文件下载
     */
    @GetMapping("/file/{chatId}")
    public ResponseEntity<Resource> download(@PathVariable("chatId") String chatId) throws IOException {
        // 1.读取文件
        Resource resource = fileService.getFile(chatId);
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        // 2.文件名编码，写入响应头
        String filename = URLEncoder.encode(Objects.requireNonNull(resource.getFilename()), StandardCharsets.UTF_8);
        // 3.返回文件
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .body(resource);
    }
}