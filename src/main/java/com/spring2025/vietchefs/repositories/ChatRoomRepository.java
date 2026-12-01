package com.spring2025.vietchefs.repositories;

import com.spring2025.vietchefs.models.entity.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ChatRoomRepository extends MongoRepository<ChatRoom, String> {
//    Optional<ChatRoom> findBySenderIdAndRecipientId(String senderId, String recipientId);
//    Optional<ChatRoom> findByChatId(String chatId);
Optional<ChatRoom> findBySenderIdAndRecipientId(String senderId, String recipientId);

}