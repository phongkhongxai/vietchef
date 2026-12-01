package com.spring2025.vietchefs.unit.services;

import com.spring2025.vietchefs.models.entity.Booking;
import com.spring2025.vietchefs.models.entity.BookingDetail;
import com.spring2025.vietchefs.models.entity.Chef;
import com.spring2025.vietchefs.models.entity.Image;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.repositories.BookingDetailRepository;
import com.spring2025.vietchefs.repositories.BookingRepository;
import com.spring2025.vietchefs.repositories.ChatMessageRepository;
import com.spring2025.vietchefs.repositories.ImageRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import com.spring2025.vietchefs.services.BookingReadAccess;
import com.spring2025.vietchefs.services.MediaAccess;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StorageAccessTest {
    private static final String BOOKING_IMAGE = "images/booking_detail/2026/11/26/photo.png";
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final BookingDetailRepository details = mock(BookingDetailRepository.class);
    private final ImageRepository images = mock(ImageRepository.class);
    private final BookingReadAccess bookingAccess = new BookingReadAccess(bookings, details);
    private final MediaAccess media = new MediaAccess(bookingAccess, images, mock(ChatMessageRepository.class), mock(UserRepository.class));

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bookingAndHistoricalReceiptRequireParticipation() {
        var booking = new Booking();
        booking.setCustomer(User.builder().id(10L).build());
        var chef = new Chef();
        chef.setId(200L);
        chef.setUser(User.builder().id(20L).build());
        booking.setChef(chef);
        var detail = new BookingDetail();
        detail.setBooking(booking);
        when(bookings.findById(1L)).thenReturn(Optional.of(booking));
        when(details.findById(2L)).thenReturn(Optional.of(detail));
        when(images.findByEntityTypeAndImageUrlEndingWith("BOOKING_DETAIL", "/" + BOOKING_IMAGE)).thenReturn(List.of(
                Image.builder().entityId(2L).imageUrl("http://localhost:9000/vietchefs-media/" + BOOKING_IMAGE).build()));
        ReflectionTestUtils.setField(media, "bucket", "vietchefs-media");

        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(VchefApiException.class, () -> bookingAccess.booking(1L)).getStatus());
        authenticate(20L, "CHEF");
        assertDoesNotThrow(() -> media.requireRead(BOOKING_IMAGE));
        authenticate(30L, "CUSTOMER");
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(VchefApiException.class, () -> bookingAccess.detail(2L)).getStatus());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(VchefApiException.class, () -> media.requireRead(BOOKING_IMAGE)).getStatus());
        authenticate(31L, "ADMIN");
        assertDoesNotThrow(() -> bookingAccess.booking(1L));
    }

    @Test
    void chatAttachmentIsVisibleToParticipantsAndCatalogIsPublic() {
        String chatImage = "chat/users/10/20/2026/11/26/chat.png";
        assertDoesNotThrow(() -> media.requireRead("images/dish/2026/11/26/dish.png"));
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(VchefApiException.class, () -> media.requireRead(chatImage)).getStatus());
        authenticate(20L, "CHEF");
        assertDoesNotThrow(() -> media.requireRead(chatImage));
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(VchefApiException.class, () -> media.requireDelete(chatImage)).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(VchefApiException.class, () -> media.uploadFolder("images/dish", null)).getStatus());
        authenticate(30L, "CUSTOMER");
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(VchefApiException.class, () -> media.requireRead(chatImage)).getStatus());
        assertDoesNotThrow(() -> media.requireDelete("media/users/30/2026/11/26/file.png"));
    }

    private static void authenticate(Long userId, String role) {
        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("test-user")
                .claim("userId", userId).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
}
