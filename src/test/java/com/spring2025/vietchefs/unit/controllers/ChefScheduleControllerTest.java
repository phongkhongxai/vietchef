package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.ChefScheduleController;
import com.spring2025.vietchefs.models.payload.requestModel.ChefMultipleScheduleRequest;
import com.spring2025.vietchefs.models.payload.requestModel.ChefScheduleRequest;
import com.spring2025.vietchefs.models.payload.requestModel.ChefScheduleUpdateRequest;
import com.spring2025.vietchefs.models.payload.responseModel.ChefScheduleResponse;
import com.spring2025.vietchefs.services.ChefScheduleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChefScheduleControllerTest {

    @Mock
    private ChefScheduleService chefScheduleService;

    private ChefScheduleController chefScheduleController;
    private ChefScheduleResponse scheduleResponse;

    @BeforeEach
    void setUp() {
        chefScheduleController = new ChefScheduleController(chefScheduleService);

        scheduleResponse = new ChefScheduleResponse();
        scheduleResponse.setId(1L);
        scheduleResponse.setDayOfWeek(2);
    }

    @Test
    void createSchedule_ShouldReturnCreatedWithSchedule() {
        ChefScheduleRequest request = new ChefScheduleRequest();
        when(chefScheduleService.createScheduleForCurrentChef(request)).thenReturn(scheduleResponse);

        ResponseEntity<ChefScheduleResponse> response = chefScheduleController.createSchedule(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(scheduleResponse, response.getBody());
        verify(chefScheduleService).createScheduleForCurrentChef(request);
    }

    @Test
    void createMultipleSchedules_ShouldReturnCreatedWithSchedules() {
        ChefMultipleScheduleRequest request = new ChefMultipleScheduleRequest();
        List<ChefScheduleResponse> schedules = List.of(scheduleResponse);
        when(chefScheduleService.createMultipleSchedulesForCurrentChef(request)).thenReturn(schedules);

        ResponseEntity<List<ChefScheduleResponse>> response = chefScheduleController.createMultipleSchedules(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(schedules, response.getBody());
        verify(chefScheduleService).createMultipleSchedulesForCurrentChef(request);
    }

    @Test
    void getScheduleById_ShouldReturnOkWithSchedule() {
        when(chefScheduleService.getScheduleById(1L)).thenReturn(scheduleResponse);

        ResponseEntity<ChefScheduleResponse> response = chefScheduleController.getScheduleById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(scheduleResponse, response.getBody());
        verify(chefScheduleService).getScheduleById(1L);
    }

    @Test
    void getSchedulesForCurrentChef_ShouldReturnOkWithSchedules() {
        List<ChefScheduleResponse> schedules = List.of(scheduleResponse);
        when(chefScheduleService.getSchedulesForCurrentChef()).thenReturn(schedules);

        ResponseEntity<List<ChefScheduleResponse>> response = chefScheduleController.getSchedulesForCurrentChef();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(schedules, response.getBody());
        verify(chefScheduleService).getSchedulesForCurrentChef();
    }

    @Test
    void updateSchedule_ShouldReturnOkWithUpdatedSchedule() {
        ChefScheduleUpdateRequest request = new ChefScheduleUpdateRequest();
        when(chefScheduleService.updateSchedule(request)).thenReturn(scheduleResponse);

        ResponseEntity<ChefScheduleResponse> response = chefScheduleController.updateSchedule(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(scheduleResponse, response.getBody());
        verify(chefScheduleService).updateSchedule(request);
    }

    @Test
    void deleteSchedule_ShouldReturnOkMessage() {
        ResponseEntity<String> response = chefScheduleController.deleteSchedule(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Chef schedule deleted successfully", response.getBody());
        verify(chefScheduleService).deleteSchedule(1L);
    }

    @Test
    void deleteSchedulesByDayOfWeek_ShouldReturnOkMessage() {
        ResponseEntity<String> response = chefScheduleController.deleteSchedulesByDayOfWeek(2);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("All chef schedules for day of week 2 deleted successfully", response.getBody());
        verify(chefScheduleService).deleteSchedulesByDayOfWeek(2);
    }
}
