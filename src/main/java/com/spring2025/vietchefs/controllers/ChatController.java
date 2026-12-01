package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.dto.ChatMessageDto;
import com.spring2025.vietchefs.services.ChatMessageService;
import com.spring2025.vietchefs.services.MediaAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class ChatController {
    private final ChatMessageService chatMessageService;
    private final MediaAccess mediaAccess;

    @MessageMapping("/chat")
    public void processMessage(@Payload ChatMessageDto chatMessage, Principal principal) {
        if (principal == null) {
            throw new VchefApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        chatMessage.setId(null);
        chatMessage.setSenderId(principal.getName());
        if ("image".equalsIgnoreCase(chatMessage.getContentType())) {
            chatMessage.setContent(mediaAccess.chatAttachment(chatMessage.getContent(), principal.getName(), chatMessage.getRecipientId()));
        }
        chatMessageService.processMessage(chatMessage);
    }

    @MessageMapping("/test-principal")
    @SendToUser("/queue/principal")
    public String testPrincipal(Principal principal) {

        System.out.println("===== WS PRINCIPAL =====");
        System.out.println("User connected: " + principal.getName());

        return "Hello " + principal.getName();
    }
}
