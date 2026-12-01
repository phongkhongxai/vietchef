package com.spring2025.vietchefs.models.payload.requestModel;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateAddressRequest {
    @NotNull(message = "Update Address's id can not be blank!")
    private Long id;

    private String title;

    @Size(max = 255, message = "Địa chỉ dài tối đa 255 ký tự.")
    private String address;
    private Double latitude;
    private Double longitude;
}
