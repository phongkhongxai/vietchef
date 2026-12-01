package com.spring2025.vietchefs.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring2025.vietchefs.models.entity.ChatMessage;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.payload.dto.ChatMessageDto;
import com.spring2025.vietchefs.repositories.ChatMessageRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChatConsumer {
    private final ChatMessageRepository chatMessageRepository;
    //private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final ObjectMapper objectMapper;

@KafkaListener(topics = "vietchef-chat-topic", groupId = "vietchef-chat-group")
public void consumeChatMessage(ChatMessageDto dto) {
        log.info(">>> [KAFKA] Nhận được tin nhắn từ topic: {}", dto.getContent());
        ChatMessage chatMessage =  modelMapper.map(dto,ChatMessage.class);
        chatMessageRepository.save(chatMessage);
        log.info(">>> [MONGODB] Đã lưu thành công tin nhắn ID: {}", chatMessage.getId());
        // Lấy recipientId làm điều kiện tìm kiếm User nhận thông báo
        String recipientId = dto.getRecipientId();
        User user = userRepository.findByUsername(recipientId).orElse(null);
        if (user != null) {
                /*
                NotificationRequest chefNotification = NotificationRequest.builder()
                        .userId(user.getId())
                        .title("Tin nhắn mới")
                        .body("Bạn có tin nhắn mới từ " + chatMessageDto.getSenderName())
                        .screen("ChatScreen")
                        .notiType("CHAT_NOTIFY")
                        .build();
                // notificationService.sendPushNotification(chefNotification);
                */
            messagingTemplate.convertAndSendToUser(
                    dto.getRecipientId(),
                    "/queue/messages",
                    dto
            );
            log.info(">>> [NOTIFY] Sắp gửi Firebase thông báo tới user: {} | Nội dung: {}",
                    user.getFullName(), dto.getContent());
        } else {
            log.warn(">>> [NOTIFY] Không tìm thấy User người nhận với ID/Username: {}", recipientId);
        }

}


}
