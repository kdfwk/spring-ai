package com.example.repository;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class InMemoryChatHistoryRepository implements ChatHistoryRepository{
   private final Map<String, List<String>> chatHistory = new HashMap<>();
    @Override
    public void save(String type, String chatId) {
//           if(!chatHistory.containsKey(type)){
//               chatHistory.put(type,new ArrayList<>());
//           }
//           List<String> ChatIds = chatHistory.get(type);
        List<String> ChatIds = chatHistory.computeIfAbsent(type, k -> new ArrayList<>());
        if (ChatIds.contains(chatId)){
               return;
           }
           ChatIds.add(chatId);
    }

    @Override
    public List<String> getHistory(String type) {
//        List<String> ChatIds = chatHistory.get(type);
//        return ChatIds == null ? new ArrayList<>() : ChatIds;
        return chatHistory.getOrDefault(type, new ArrayList<>());
    }
}
