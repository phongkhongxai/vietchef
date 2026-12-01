package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.ChefBlockedDateController;
import com.spring2025.vietchefs.models.payload.requestModel.ChefBlockedDateRangeRequest;
import com.spring2025.vietchefs.models.payload.requestModel.ChefBlockedDateRequest;
import com.spring2025.vietchefs.models.payload.requestModel.ChefBlockedDateUpdateRequest;
import com.spring2025.vietchefs.models.payload.responseModel.ChefBlockedDateResponse;
import com.spring2025.vietchefs.services.ChefBlockedDateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChefBlockedDateControllerTest {

    @Mock
    private ChefBlockedDateService blockedDateService;

    private ChefBlockedDateController chefBlockedDateController;
    private ChefBlockedDateResponse blockedDateResponse;

    @BeforeEach
    void setUp() {
        chefBlockedDateController = new ChefBlockedDateController(blockedDateService);

        blockedDateResponse = new ChefBlockedDateResponse();
        blockedDateResponse.setBlockId(1L);
        blockedDateResponse.setBlockedDate(LocalDate.of(2026, 6, 15));
    }

    @Test
    void createBlockedDate_ShouldReturnCreatedWithBlockedDate() {
        ChefBlockedDateRequest request = new ChefBlockedDateRequest();
        when(blockedDateService.createBlockedDateForCurrentChef(request)).thenReturn(blockedDateResponse);

        ResponseEntity<ChefBlockedDateResponse> response = chefBlockedDateController.createBlockedDate(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(blockedDateResponse, response.getBody());
        verify(blockedDateService).createBlockedDateForCurrentChef(request);
    }

    @Test
    void getBlockedDateById_ShouldReturnOkWithBlockedDate() {
        when(blockedDateService.getBlockedDateById(1L)).thenReturn(blockedDateResponse);

        ResponseEntity<ChefBlockedDateResponse> response = chefBlockedDateController.getBlockedDateById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(blockedDateResponse, response.getBody());
        verify(blockedDateService).getBlockedDateById(1L);
    }

    @Test
    void getAllBlockedDatesForCurrentChef_ShouldReturnOkWithBlockedDates() {
        List<ChefBlockedDateResponse> blockedDates = List.of(blockedDateResponse);
        when(blockedDateService.getBlockedDatesForCurrentChef()).thenReturn(blockedDates);

        ResponseEntity<List<ChefBlockedDateResponse>> response =
                chefBlockedDateController.getAllBlockedDatesForCurrentChef();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(blockedDates, response.getBody());
        verify(blockedDateService).getBlockedDatesForCurrentChef();
    }

    @Test
    void getBlockedDatesBetween_ShouldReturnOkWithBlockedDates() {
        LocalDate startDate = LocalDate.of(2026, 6, 15);
        LocalDate endDate = LocalDate.of(2026, 6, 20);
        List<ChefBlockedDateResponse> blockedDates = List.of(blockedDateResponse);
        when(blockedDateService.getBlockedDatesForCurrentChefBetween(startDate, endDate)).thenReturn(blockedDates);

        ResponseEntity<List<ChefBlockedDateResponse>> response =
                chefBlockedDateController.getBlockedDatesBetween(startDate, endDate);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(blockedDates, response.getBody());
        verify(blockedDateService).getBlockedDatesForCurrentChefBetween(startDate, endDate);
    }

    @Test
    void updateBlockedDate_ShouldReturnOkWithUpdatedBlockedDate() {
        ChefBlockedDateUpdateRequest request = new ChefBlockedDateUpdateRequest();
        when(blockedDateService.updateBlockedDate(request)).thenReturn(blockedDateResponse);

        ResponseEntity<ChefBlockedDateResponse> response = chefBlockedDateController.updateBlockedDate(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(blockedDateResponse, response.getBody());
        verify(blockedDateService).updateBlockedDate(request);
    }

    @Test
    void deleteBlockedDate_ShouldReturnOkMessage() {
        ResponseEntity<String> response = chefBlockedDateController.deleteBlockedDate(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Blocked date deleted successfully", response.getBody());
        verify(blockedDateService).deleteBlockedDate(1L);
    }

    @Test
    void createBlockedDateRange_ShouldReturnCreatedWithBlockedDates() {
        ChefBlockedDateRangeRequest request = new ChefBlockedDateRangeRequest();
        List<ChefBlockedDateResponse> blockedDates = List.of(blockedDateResponse);
        when(blockedDateService.createBlockedDateRangeForCurrentChef(request)).thenReturn(blockedDates);

        ResponseEntity<List<ChefBlockedDateResponse>> response =
                chefBlockedDateController.createBlockedDateRange(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(blockedDates, response.getBody());
        verify(blockedDateService).createBlockedDateRangeForCurrentChef(request);
    }
}
