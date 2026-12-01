package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.SupportController;
import com.spring2025.vietchefs.models.entity.Role;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.exception.GlobalExceptionHandler;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.dto.ChatMessageDto;
import com.spring2025.vietchefs.repositories.ChatMessageRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import com.spring2025.vietchefs.services.ChatRoomService;
import com.spring2025.vietchefs.services.impl.ChatMessageServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SupportContactTest {
    @Test
    void returnsTheActiveAdministratorFromTheDatabase() throws Exception {
        var users = mock(UserRepository.class);
        when(users.findActiveSupportAdmins(PageRequest.of(0, 1))).thenReturn(List.of(admin("real-admin", false)));
        var mvc = MockMvcBuilders.standaloneSetup(new SupportController(users, "")).build();

        mvc.perform(get("/api/v1/support/contact").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("real-admin"))
                .andExpect(jsonPath("$.fullName").value("VietChef Admin"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void configuredSupportMustBeAnActiveAdmin() throws Exception {
        var users = mock(UserRepository.class);
        when(users.findByUsername("chosen-admin")).thenReturn(Optional.of(admin("chosen-admin", false)));
        when(users.findByUsername("blocked-admin")).thenReturn(Optional.of(admin("blocked-admin", true)));

        assertEquals("chosen-admin", new SupportController(users, " chosen-admin ").contact().username());
        var mvc = MockMvcBuilders.standaloneSetup(new SupportController(users, "blocked-admin"))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/api/v1/support/contact").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @SuppressWarnings("unchecked")
    void missingChatRecipientCannotCreateARoomOrPublishAMessage() {
        var users = mock(UserRepository.class);
        when(users.findByUsername("missing-admin")).thenReturn(Optional.empty());
        var messages = mock(ChatMessageRepository.class);
        var rooms = mock(ChatRoomService.class);
        KafkaTemplate<String, ChatMessageDto> kafka = mock(KafkaTemplate.class);
        var service = new ChatMessageServiceImpl(messages, rooms, users, null, kafka, null);
        var message = new ChatMessageDto();
        message.setSenderId("customer");
        message.setRecipientId("missing-admin");
        message.setContentType("text");
        message.setContent("Support request");

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(VchefApiException.class,
                () -> service.processMessage(message)).getStatus());
        verifyNoInteractions(messages, rooms, kafka);
    }

    private User admin(String username, boolean banned) {
        return User.builder().username(username).fullName("VietChef Admin")
                .role(Role.builder().roleName("ADMIN").build()).emailVerified(true).isBanned(banned).build();
    }
}
