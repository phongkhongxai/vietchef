package com.spring2025.vietchefs.models.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

//@Entity
//@Table(name = "chat_rooms")
//@Data
//@AllArgsConstructor
//@NoArgsConstructor
//@Builder
//public class ChatRoom {
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//    @Column(name = "chat_id", nullable = false)
//    private String chatId;
//    @Column(name = "sender_id", nullable = false)
//    private String senderId;
//    @Column(name = "recipient_id", nullable = false)
//    private String recipientId;
//}
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "chat_rooms") // Thay thế @Entity và @Table
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChatRoom {

    @Id
    private String id; // Chuyển sang String để đồng bộ với cấu trúc MongoDB

    @Field("chat_id")
    private String chatId;

    @Field("sender_id")
    private String senderId;

    @Field("recipient_id")
    private String recipientId;
}
