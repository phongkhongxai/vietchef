package com.spring2025.vietchefs.services;

import com.spring2025.vietchefs.models.entity.Booking;
import com.spring2025.vietchefs.models.entity.BookingDetail;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.repositories.BookingDetailRepository;
import com.spring2025.vietchefs.repositories.BookingRepository;
import com.spring2025.vietchefs.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingReadAccess {
    private final BookingRepository bookings;
    private final BookingDetailRepository details;

    public Booking booking(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Booking booking = bookings.findById(id)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        requireParticipant(booking, userId);
        return booking;
    }

    public BookingDetail detail(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        BookingDetail detail = details.findById(id)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "Booking detail not found"));
        requireParticipant(detail.getBooking(), userId);
        return detail;
    }

    private void requireParticipant(Booking booking, Long userId) {
        if (!SecurityUtils.isAdmin() && !userId.equals(booking.getCustomer().getId())
                && !userId.equals(booking.getChef().getUser().getId())) {
            throw new VchefApiException(HttpStatus.FORBIDDEN, "You do not have access to this booking");
        }
    }
}
