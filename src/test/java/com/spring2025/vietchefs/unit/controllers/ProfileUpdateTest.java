package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.ChefController;
import com.spring2025.vietchefs.controllers.UserController;
import com.spring2025.vietchefs.models.exception.GlobalExceptionHandler;
import com.spring2025.vietchefs.models.payload.dto.UserDto;
import com.spring2025.vietchefs.models.payload.requestModel.ChefRequestDto;
import com.spring2025.vietchefs.models.payload.requestModel.UserRequest;
import com.spring2025.vietchefs.models.payload.responseModel.ChefResponseDto;
import com.spring2025.vietchefs.services.ChefService;
import com.spring2025.vietchefs.services.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProfileUpdateTest {
    @Mock
    private UserService userService;
    @Mock
    private ChefService chefService;
    @InjectMocks
    private UserController userController;
    @InjectMocks
    private ChefController chefController;

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bindsIsoBirthDateAndAvatarFromMultipartPutWithOptionalFieldsOmitted() throws Exception {
        authenticateAs(42L);
        var existing = new UserDto();
        existing.setId(42L);
        when(userService.getProfileUserByUsernameOrEmail("test-user", "test-user")).thenReturn(existing);
        when(userService.updateProfile(eq(42L), any(UserRequest.class))).thenReturn(existing);
        var mvc = MockMvcBuilders.standaloneSetup(userController).build();

        mvc.perform(multipart(HttpMethod.PUT, "/api/v1/users/profile")
                        .file(new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[] {1}))
                        .param("fullName", "VietChef User")
                        .param("dob", "1995-01-02"))
                .andExpect(status().isOk());

        var request = ArgumentCaptor.forClass(UserRequest.class);
        verify(userService).updateProfile(eq(42L), request.capture());
        assertEquals("VietChef User", request.getValue().getFullName());
        assertEquals(LocalDate.of(1995, 1, 2), request.getValue().getDob());
        assertEquals("avatar.jpg", request.getValue().getFile().getOriginalFilename());
        assertNull(request.getValue().getPhone());
        assertNull(request.getValue().getGender());
    }

    @Test
    void updatesChefForTheJwtUser() throws Exception {
        authenticateAs(42L);
        when(chefService.updateChefBySelf(eq(42L), any(ChefRequestDto.class))).thenReturn(new ChefResponseDto());
        var mvc = MockMvcBuilders.standaloneSetup(chefController).build();

        mvc.perform(put("/api/v1/chefs/my-chef").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"Vietnamese cuisine\",\"country\":\"Vietnam\"}"))
                .andExpect(status().isOk());

        var request = ArgumentCaptor.forClass(ChefRequestDto.class);
        verify(chefService).updateChefBySelf(eq(42L), request.capture());
        assertEquals("Vietnamese cuisine", request.getValue().getBio());
        assertEquals("Vietnam", request.getValue().getCountry());
        assertNull(request.getValue().getAddress());
    }

    @Test
    void cannotUpdateChefWithoutJwt() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(chefController).setControllerAdvice(new GlobalExceptionHandler()).build();

        mvc.perform(put("/api/v1/chefs/my-chef").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(chefService);
    }

    private void authenticateAs(long userId) {
        var jwt = Jwt.withTokenValue("test-token").header("alg", "HS256").subject("test-user")
                .claim("userId", userId).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
