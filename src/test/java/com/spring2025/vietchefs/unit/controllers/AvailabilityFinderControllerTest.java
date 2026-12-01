package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.AvailabilityFinderController;
import com.spring2025.vietchefs.models.payload.requestModel.AvailableTimeSlotRequest;
import com.spring2025.vietchefs.models.payload.responseModel.AvailableTimeSlotResponse;
import com.spring2025.vietchefs.services.AvailabilityFinderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityFinderControllerTest {

    @Mock
    private AvailabilityFinderService availabilityFinderService;

    private AvailabilityFinderController availabilityFinderController;
    private AvailableTimeSlotResponse slotResponse;

    @BeforeEach
    void setUp() {
        availabilityFinderController = new AvailabilityFinderController(availabilityFinderService);

        slotResponse = AvailableTimeSlotResponse.builder()
                .chefId(1L)
                .date(LocalDate.of(2026, 6, 15))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(11, 0))
                .build();
    }

    @Test
    void findAvailableTimeSlotsInSingleDate_ShouldReturnOkWithSlots() {
        LocalDate date = LocalDate.of(2026, 6, 15);
        List<Long> dishIds = List.of(10L, 11L);
        List<AvailableTimeSlotResponse> slots = List.of(slotResponse);
        when(availabilityFinderService.findAvailableTimeSlotsWithInSingleDate(
                1L, date, "HCMC", 2L, dishIds, 4, 6)).thenReturn(slots);

        ResponseEntity<List<AvailableTimeSlotResponse>> response =
                availabilityFinderController.findAvailableTimeSlotsInSingleDate(
                        1L, date, "HCMC", 2L, dishIds, 4, 6);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(slots, response.getBody());
        verify(availabilityFinderService).findAvailableTimeSlotsWithInSingleDate(
                1L, date, "HCMC", 2L, dishIds, 4, 6);
    }

    @Test
    void findAvailableTimeSlotsInMultipleDates_ShouldReturnOkWithSlots() {
        List<AvailableTimeSlotRequest> requests = List.of(new AvailableTimeSlotRequest());
        List<AvailableTimeSlotResponse> slots = List.of(slotResponse);
        when(availabilityFinderService.findAvailableTimeSlotsWithInMultipleDates(
                1L, "HCMC", 4, 6, requests)).thenReturn(slots);

        ResponseEntity<List<AvailableTimeSlotResponse>> response =
                availabilityFinderController.findAvailableTimeSlotsInMultipleDates(
                        1L, "HCMC", 4, 6, requests);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(slots, response.getBody());
        verify(availabilityFinderService).findAvailableTimeSlotsWithInMultipleDates(
                1L, "HCMC", 4, 6, requests);
    }
}
