package com.example.controller;

import com.example.entity.vo.MessageVO;
import com.example.repository.ChatHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@RestController
@RequestMapping("/ai/history")
public class ChatHistoryController {
  private final ChatHistoryRepository chatHistoryRepository;
  private final ChatMemory chatMemory;
  @RequestMapping("/{type}")
 public List<String> getHistory(@PathVariable("type") String type){

      return chatHistoryRepository.getHistory(type);
  }
    @RequestMapping("/{type}/{chatId}")
    public List<MessageVO> getHistory(@PathVariable("type") String type,@PathVariable("chatId") String chatId){
        List<Message> messages = chatMemory.get(chatId);
        if (messages == null){
            return new ArrayList<>();
        }
        return messages.stream().map(message -> new MessageVO(message)).toList();
    }
}
