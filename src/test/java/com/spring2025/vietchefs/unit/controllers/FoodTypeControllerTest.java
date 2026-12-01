package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.FoodTypeController;
import com.spring2025.vietchefs.models.payload.dto.FoodTypeDto;
import com.spring2025.vietchefs.services.FoodTypeService;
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
class FoodTypeControllerTest {

    @Mock
    private FoodTypeService foodTypeService;

    private FoodTypeController foodTypeController;
    private FoodTypeDto foodTypeDto;

    @BeforeEach
    void setUp() {
        foodTypeController = new FoodTypeController(foodTypeService);
        foodTypeDto = new FoodTypeDto(1L, "Vietnamese");
    }

    @Test
    void createFoodType_ShouldReturnCreatedWithCreatedFoodType() {
        when(foodTypeService.createFoodType(foodTypeDto)).thenReturn(foodTypeDto);

        ResponseEntity<?> response = foodTypeController.createFoodType(foodTypeDto);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(foodTypeDto, response.getBody());
        verify(foodTypeService).createFoodType(foodTypeDto);
    }

    @Test
    void getAllFoodTypes_ShouldReturnOkWithFoodTypes() {
        List<FoodTypeDto> foodTypes = List.of(foodTypeDto);
        when(foodTypeService.getAllFoodTypes()).thenReturn(foodTypes);

        ResponseEntity<?> response = foodTypeController.getAllFoodTypes();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(foodTypes, response.getBody());
        verify(foodTypeService).getAllFoodTypes();
    }

    @Test
    void getById_ShouldReturnOkWithFoodType() {
        when(foodTypeService.getById(1L)).thenReturn(foodTypeDto);

        ResponseEntity<?> response = foodTypeController.getById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(foodTypeDto, response.getBody());
        verify(foodTypeService).getById(1L);
    }

    @Test
    void updateType_ShouldReturnOkWithUpdatedFoodType() {
        when(foodTypeService.updateType(1L, foodTypeDto)).thenReturn(foodTypeDto);

        ResponseEntity<?> response = foodTypeController.updateType(1L, foodTypeDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(foodTypeDto, response.getBody());
        verify(foodTypeService).updateType(1L, foodTypeDto);
    }

    @Test
    void deleteType_ShouldReturnNoContentWithServiceMessage() {
        when(foodTypeService.deleteType(1L)).thenReturn("Deleted FoodType successfully");

        ResponseEntity<String> response = foodTypeController.deleteType(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertEquals("Deleted FoodType successfully", response.getBody());
        verify(foodTypeService).deleteType(1L);
    }
}
