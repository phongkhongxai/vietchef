package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.FavoriteChefController;
import com.spring2025.vietchefs.models.payload.dto.FavoriteChefDto;
import com.spring2025.vietchefs.models.payload.dto.UserDto;
import com.spring2025.vietchefs.models.payload.responseModel.FavoriteChefsResponse;
import com.spring2025.vietchefs.services.FavoriteChefService;
import com.spring2025.vietchefs.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteChefControllerTest {

    @Mock
    private FavoriteChefService favoriteChefService;

    @Mock
    private UserService userService;

    private FavoriteChefController favoriteChefController;

    @BeforeEach
    void setUp() {
        favoriteChefController = new FavoriteChefController(favoriteChefService, userService);
    }

    @Test
    void addFavoriteChef_ShouldReturnCreatedWithFavoriteChef() {
        FavoriteChefDto favoriteChefDto = new FavoriteChefDto();
        favoriteChefDto.setUserId(1L);
        favoriteChefDto.setChefId(2L);
        when(favoriteChefService.addFavoriteChef(1L, 2L)).thenReturn(favoriteChefDto);

        ResponseEntity<FavoriteChefDto> response = favoriteChefController.addFavoriteChef(1L, 2L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(favoriteChefDto, response.getBody());
        verify(favoriteChefService).addFavoriteChef(1L, 2L);
    }

    @Test
    void removeFavoriteChef_ShouldReturnOkMessage() {
        ResponseEntity<String> response = favoriteChefController.removeFavoriteChef(1L, 2L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Chef removed from favorites successfully", response.getBody());
        verify(favoriteChefService).removeFavoriteChef(1L, 2L);
    }

    @Test
    void getFavoriteChefs_ShouldReturnOkWithPagedResponse() {
        FavoriteChefsResponse favoriteChefsResponse = new FavoriteChefsResponse();
        when(favoriteChefService.getFavoriteChefs(1L, 0, 10, "id", "asc")).thenReturn(favoriteChefsResponse);

        ResponseEntity<FavoriteChefsResponse> response =
                favoriteChefController.getFavoriteChefs(1L, 0, 10, "id", "asc");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(favoriteChefsResponse, response.getBody());
        verify(favoriteChefService).getFavoriteChefs(1L, 0, 10, "id", "asc");
    }

    @Test
    void getFavoriteChefsNearBy_ShouldResolveUserAndReturnOkWithPagedResponse() {
        UserDetails userDetails = User.withUsername("customer@example.com").password("password").roles("CUSTOMER").build();
        UserDto userDto = new UserDto();
        userDto.setId(7L);
        FavoriteChefsResponse favoriteChefsResponse = new FavoriteChefsResponse();
        when(userService.getProfileUserByUsernameOrEmail("customer@example.com", "customer@example.com")).thenReturn(userDto);
        when(favoriteChefService.getFavoriteChefsNearBy(7L, 10.5, 106.7, 3.0, 0, 10, "id", "asc"))
                .thenReturn(favoriteChefsResponse);

        ResponseEntity<FavoriteChefsResponse> response = favoriteChefController.getFavoriteChefsNearBy(
                userDetails, 10.5, 106.7, 3.0, 0, 10, "id", "asc");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(favoriteChefsResponse, response.getBody());
        verify(userService).getProfileUserByUsernameOrEmail("customer@example.com", "customer@example.com");
        verify(favoriteChefService).getFavoriteChefsNearBy(7L, 10.5, 106.7, 3.0, 0, 10, "id", "asc");
    }

    @Test
    void isChefFavorite_ShouldReturnOkWithBoolean() {
        when(favoriteChefService.isChefFavorite(1L, 2L)).thenReturn(true);

        ResponseEntity<Boolean> response = favoriteChefController.isChefFavorite(1L, 2L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(Boolean.TRUE, response.getBody());
        verify(favoriteChefService).isChefFavorite(1L, 2L);
    }
}
