package com.spring2025.vietchefs.repositories;

import com.spring2025.vietchefs.models.entity.ChatMessage;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    List<ChatMessage> findByChatId(String chatId);
    List<ChatMessage> findByContentTypeAndContentEndingWith(String contentType, String suffix);
    List<ChatMessage> findByChatIdContainingIgnoreCase(String username);
//    @Query("SELECT m FROM ChatMessage m WHERE LOWER(m.chatId) LIKE LOWER(CONCAT(:username, '_%')) OR LOWER(m.chatId) LIKE LOWER(CONCAT('%_', :username))")
//    List<ChatMessage> findByUserInChatId(@Param("username") String username);

    // 3. Hàm thay thế cho câu SELECT SQL cũ bằng Query Method của MongoDB
    // Hàm này tương đương với việc tìm các tin nhắn có chatId bắt đầu bằng username_ hoặc kết thúc bằng _username
    List<ChatMessage> findByChatIdStartingWithIgnoreCaseOrChatIdEndingWithIgnoreCase(String prefix, String suffix);

    // --- HOẶC muốn dùng @Query của MongoDB thì viết như dưới đây (chọn 1 trong 2 cách) ---
    // @Query("{ '$or': [ { 'chat_id': { '$regex': '^?0_', '$options': 'i' } }, { 'chat_id': { '$regex': '_?0$', '$options': 'i' } } ] }")
    // List<ChatMessage> findByUserInChatId(String username);

}
