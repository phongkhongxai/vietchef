package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.payload.dto.ChatMessageDto;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.services.ChatMessageService;
import com.spring2025.vietchefs.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MessageController {

    private final ChatMessageService chatMessageService;

    @GetMapping("/messages/{senderId}/{recipientId}")
    public ResponseEntity<List<ChatMessageDto>> findChatMessages(
            @PathVariable String senderId,
            @PathVariable String recipientId
    ) {
        String username = SecurityUtils.getCurrentUsername();
        if (!username.equals(senderId) && !username.equals(recipientId)) throw forbidden();
        return ResponseEntity.ok(chatMessageService.findChatMessages(senderId, recipientId));
    }
    @GetMapping("/conversations/{username}")
    public ResponseEntity<List<ChatMessageDto>> getConversationsOfUser(
            @PathVariable String username
    ) {
        if (!SecurityUtils.getCurrentUsername().equals(username)) throw forbidden();
        return ResponseEntity.ok(chatMessageService.getConversationsOfUser(username));
    }

    private VchefApiException forbidden() {
        return new VchefApiException(HttpStatus.FORBIDDEN, "You do not have access to this conversation");
    }
}
