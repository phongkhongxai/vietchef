package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.payload.responseModel.ChatboxResponse;
import com.spring2025.vietchefs.services.chatbot.ChatbotService;
import com.spring2025.vietchefs.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chatbot")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('CHEF')")
    @PostMapping(value = "/ask", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatboxResponse> chatWithAI(@Valid @RequestBody ChatbotRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                chatbotService.processMessage(SecurityUtils.getCurrentUserId(), request.message(), request.locale()));
    }

    public record ChatbotRequest(@NotBlank @Size(max = 500) String message,
                                 @NotBlank @Pattern(regexp = "vi|en") String locale) {
        @Override
        public String toString() {
            return "ChatbotRequest";
        }
    }
}
