package com.spring2025.vietchefs.unit.services;

import com.spring2025.vietchefs.models.entity.FoodType;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.dto.FoodTypeDto;
import com.spring2025.vietchefs.repositories.FoodTypeRepository;
import com.spring2025.vietchefs.services.impl.FoodTypeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FoodTypeServiceTest {

    @Mock
    private FoodTypeRepository foodTypeRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private FoodTypeServiceImpl foodTypeService;

    private FoodType foodType;
    private FoodTypeDto foodTypeDto;

    @BeforeEach
    void setUp() {
        foodType = new FoodType();
        foodType.setId(1L);
        foodType.setName("Vietnamese");
        foodType.setIsDeleted(false);

        foodTypeDto = new FoodTypeDto(1L, "Vietnamese");
    }

    @Test
    void createFoodType_WhenNameIsUnique_ShouldSaveAndReturnDto() {
        FoodType unsavedFoodType = new FoodType();
        unsavedFoodType.setName("Vietnamese");
        when(foodTypeRepository.findByName("Vietnamese")).thenReturn(null);
        when(modelMapper.map(foodTypeDto, FoodType.class)).thenReturn(unsavedFoodType);
        when(foodTypeRepository.save(unsavedFoodType)).thenReturn(foodType);
        when(modelMapper.map(foodType, FoodTypeDto.class)).thenReturn(foodTypeDto);

        FoodTypeDto result = foodTypeService.createFoodType(foodTypeDto);

        assertEquals(foodTypeDto, result);
        verify(foodTypeRepository).save(unsavedFoodType);
    }

    @Test
    void createFoodType_WhenNameAlreadyExists_ShouldThrowRuntimeException() {
        when(foodTypeRepository.findByName("Vietnamese")).thenReturn(foodType);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> foodTypeService.createFoodType(foodTypeDto));

        assertEquals("Food type already exists", exception.getMessage());
        verify(foodTypeRepository, never()).save(any(FoodType.class));
    }

    @Test
    void updateType_WhenFoodTypeExists_ShouldUpdateNameAndReturnDto() {
        FoodTypeDto updateDto = new FoodTypeDto(null, "Fusion");
        FoodTypeDto updatedDto = new FoodTypeDto(1L, "Fusion");
        when(foodTypeRepository.findById(1L)).thenReturn(Optional.of(foodType));
        when(foodTypeRepository.save(foodType)).thenReturn(foodType);
        when(modelMapper.map(foodType, FoodTypeDto.class)).thenReturn(updatedDto);

        FoodTypeDto result = foodTypeService.updateType(1L, updateDto);

        assertEquals("Fusion", foodType.getName());
        assertEquals(updatedDto, result);
        verify(foodTypeRepository).save(foodType);
    }

    @Test
    void updateType_WhenFoodTypeDoesNotExist_ShouldThrowVchefApiException() {
        when(foodTypeRepository.findById(99L)).thenReturn(Optional.empty());

        VchefApiException exception = assertThrows(VchefApiException.class,
                () -> foodTypeService.updateType(99L, foodTypeDto));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertTrue(exception.getMessage().contains("Dish not found with id: 99"));
        verify(foodTypeRepository, never()).save(any(FoodType.class));
    }

    @Test
    void deleteType_WhenFoodTypeExists_ShouldSoftDeleteAndReturnMessage() {
        ArgumentCaptor<FoodType> foodTypeCaptor = ArgumentCaptor.forClass(FoodType.class);
        when(foodTypeRepository.findById(1L)).thenReturn(Optional.of(foodType));

        String result = foodTypeService.deleteType(1L);

        assertEquals("Deleted FoodType successfully", result);
        verify(foodTypeRepository).save(foodTypeCaptor.capture());
        assertTrue(foodTypeCaptor.getValue().getIsDeleted());
    }

    @Test
    void getAllFoodTypes_ShouldMapAllNotDeletedFoodTypes() {
        FoodTypeDto dto = new FoodTypeDto(1L, "Vietnamese");
        when(foodTypeRepository.findAllNotDeleted()).thenReturn(List.of(foodType));
        when(modelMapper.map(foodType, FoodTypeDto.class)).thenReturn(dto);

        List<FoodTypeDto> result = foodTypeService.getAllFoodTypes();

        assertEquals(List.of(dto), result);
        verify(foodTypeRepository).findAllNotDeleted();
    }

    @Test
    void getById_WhenFoodTypeExists_ShouldReturnMappedDto() {
        when(foodTypeRepository.findById(1L)).thenReturn(Optional.of(foodType));
        when(modelMapper.map(foodType, FoodTypeDto.class)).thenReturn(foodTypeDto);

        FoodTypeDto result = foodTypeService.getById(1L);

        assertEquals(foodTypeDto, result);
        verify(foodTypeRepository).findById(1L);
    }
}
