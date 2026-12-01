package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.AddressController;
import com.spring2025.vietchefs.models.payload.requestModel.CreateAddressRequest;
import com.spring2025.vietchefs.models.payload.requestModel.UpdateAddressRequest;
import com.spring2025.vietchefs.models.payload.responseModel.AddressResponse;
import com.spring2025.vietchefs.services.AddressService;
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
class AddressControllerTest {

    @Mock
    private AddressService addressService;

    private AddressController addressController;
    private AddressResponse addressResponse;

    @BeforeEach
    void setUp() {
        addressController = new AddressController(addressService);

        addressResponse = new AddressResponse();
        addressResponse.setId(1L);
        addressResponse.setTitle("Home");
        addressResponse.setAddress("123 Main St");
    }

    @Test
    void getAddressById_ShouldReturnOkWithServiceResponse() {
        when(addressService.getAddressById(1L)).thenReturn(addressResponse);

        ResponseEntity<AddressResponse> response = addressController.getAddressById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(addressResponse, response.getBody());
        verify(addressService).getAddressById(1L);
    }

    @Test
    void getAddressesFromUser_ShouldReturnOkWithAddresses() {
        List<AddressResponse> addresses = List.of(addressResponse);
        when(addressService.getAddressesFromUser()).thenReturn(addresses);

        ResponseEntity<List<AddressResponse>> response = addressController.getAddressesFromUser();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(addresses, response.getBody());
        verify(addressService).getAddressesFromUser();
    }

    @Test
    void createAddress_ShouldReturnCreatedWithCreatedAddress() {
        CreateAddressRequest request = new CreateAddressRequest();
        request.setTitle("Home");
        request.setAddress("123 Main St");
        when(addressService.createAddress(request)).thenReturn(addressResponse);

        ResponseEntity<AddressResponse> response = addressController.createAddress(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(addressResponse, response.getBody());
        verify(addressService).createAddress(request);
    }

    @Test
    void updateAddress_ShouldReturnOkWithUpdatedAddress() {
        UpdateAddressRequest request = new UpdateAddressRequest();
        request.setId(1L);
        request.setTitle("Updated Home");
        when(addressService.updateAddress(request)).thenReturn(addressResponse);

        ResponseEntity<AddressResponse> response = addressController.updateAddress(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(addressResponse, response.getBody());
        verify(addressService).updateAddress(request);
    }

    @Test
    void deleteAddress_ShouldReturnOkMessage() {
        ResponseEntity<String> response = addressController.deleteAddress(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Address deleted successfully", response.getBody());
        verify(addressService).deleteAddress(1L);
    }
}
