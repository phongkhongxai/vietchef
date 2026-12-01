package com.spring2025.vietchefs.services.chatbot;

import com.spring2025.vietchefs.controllers.ChatbotController;
import com.spring2025.vietchefs.models.exception.GlobalExceptionHandler;
import com.spring2025.vietchefs.models.payload.responseModel.ChatboxResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(ChatbotControllerTest.Config.class)
class ChatbotControllerTest {
    private static final String PATH = "/api/v1/chatbot/ask";
    private static final String BODY = "{\"message\":\"VietChef là gì?\",\"locale\":\"vi\"}";
    @Autowired
    WebApplicationContext context;
    @Autowired
    ChatbotService service;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        reset(service);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void authorizesBothAllowedRolesAndUsesJwtUserId() throws Exception {
        when(service.processMessage(42L, "VietChef là gì?", "vi")).thenReturn(new ChatboxResponse("FAQ", false));
        for (String role : new String[]{"ROLE_CUSTOMER", "ROLE_CHEF"}) {
            mvc.perform(post(PATH).with(jwt().jwt(token -> token.claim("userId", 42))
                            .authorities(new SimpleGrantedAuthority(role))).contentType(MediaType.APPLICATION_JSON).content(BODY))
                    .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(jsonPath("$.reply").value("FAQ")).andExpect(jsonPath("$.suggestContactAdmin").value(false));
        }
        verify(service, times(2)).processMessage(42L, "VietChef là gì?", "vi");
    }

    @Test
    void rejectsAnonymousAndOtherRoles() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isUnauthorized());
        mvc.perform(post(PATH).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void validatesJsonAndRefusesLegacyQueryInput() throws Exception {
        var customer = jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
        mvc.perform(post(PATH).with(customer).queryParam("message", "VietChef").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        mvc.perform(post(PATH).with(customer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + "x".repeat(501) + "\",\"locale\":\"vi\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(PATH).with(customer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"FAQ\",\"locale\":\"fr\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @EnableMethodSecurity
    @Import({ChatbotController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean
        ChatbotService chatbotService() {
            return mock(ChatbotService.class);
        }

        @Bean
        SecurityFilterChain security(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable)
                    .exceptionHandling(errors -> errors.authenticationEntryPoint(
                            (request, response, ex) -> response.sendError(401)))
                    .authorizeHttpRequests(auth -> auth.anyRequest().authenticated()).build();
        }
    }
}
