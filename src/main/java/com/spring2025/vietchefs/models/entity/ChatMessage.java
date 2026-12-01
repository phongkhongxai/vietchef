package com.spring2025.vietchefs.models.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

//@Entity
//@Table(name = "chat_messages")
//@Data
//@AllArgsConstructor
//@NoArgsConstructor
//@Builder
//public class ChatMessage {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @Column(name = "chat_id", nullable = false)
//    private String chatId;
//
//    @Column(name = "sender_id", nullable = false)
//    private String senderId;
//
//    @Column(name = "recipient_id", nullable = false)
//    private String recipientId;
//
//    @Column(name = "sender_name", nullable = false)
//    private String senderName;
//
//    @Column(name = "recipient_name", nullable = false)
//    private String recipientName;
//
//    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
//    private String content;
//    @Column(updatable = false)
//    @Builder.Default
//    private LocalDateTime timestamp = LocalDateTime.now();
//    @Column(name = "content_type", nullable = false)
//    private String contentType;
//}
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "chat_messages")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChatMessage {

    @Id
    private String id;

    @Field("chat_id")
    private String chatId;

    @Field("sender_id")
    private String senderId;

    @Field("recipient_id")
    private String recipientId;

    @Field("sender_name")
    private String senderName;

    @Field("recipient_name")
    private String recipientName;

    private String content;

    private LocalDateTime timestamp = LocalDateTime.now();

    @Field("content_type")
    private String contentType;
}
