package com.spring2025.vietchefs.models.payload.requestModel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateAddressRequest {
    private String title;

    @NotBlank(message = "Address can not be blank!")
    @Size(max = 255, message = "Địa chỉ dài tối đa 255 ký tự.")
    private String address;
    private Double latitude;
    private Double longitude;
}
