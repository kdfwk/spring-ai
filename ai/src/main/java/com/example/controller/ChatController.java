package com.example.controller;

import com.example.repository.ChatHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.content.Media;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.util.MimeType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class ChatController {
    private final ChatClient chatClient;
    private final ChatHistoryRepository chatHistoryRepository;
    @RequestMapping(value = "/chat", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(@RequestParam("prompt") String prompt,
                             @RequestParam("chatId")String chatId,
                             @RequestParam(value = "files",required = false)List<MultipartFile> files) {

        chatHistoryRepository.save("chat", chatId);
        if (files == null && files.isEmpty()) {
            return chatClient.prompt()
                    .user(prompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                    .stream().content();
        } else {
            List<Media> medias = files.stream().map(file -> new Media(MimeType.valueOf(file.getContentType()), file.getResource())).toList();
            return chatClient.prompt()
                    .user(p->p.text(prompt).media(medias.toArray(Media[]::new)))
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                    .stream().content();
        }

    }
}
