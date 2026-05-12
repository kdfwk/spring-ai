package com.example.controller;

import com.example.entity.vo.MessageVO;
import com.example.repository.ChatHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class CostomerServiceController {
  private final ChatClient ServiceChatClient;
  private final ChatHistoryRepository chatHistoryRepository;
    @RequestMapping(value = "/service", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(String prompt, String chatId) {
        chatHistoryRepository.save("service",chatId);
        return ServiceChatClient.prompt().user(prompt).advisors(a->a.param(ChatMemory.CONVERSATION_ID,chatId))
                .stream().content()
                ;
    }
}
