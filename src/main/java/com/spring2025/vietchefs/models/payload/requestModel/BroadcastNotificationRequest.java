package com.spring2025.vietchefs.models.payload.requestModel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BroadcastNotificationRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề.")
        @Size(max = 100, message = "Tiêu đề dài tối đa 100 ký tự.")
        String title,
        @NotBlank(message = "Vui lòng nhập nội dung.")
        @Size(max = 255, message = "Nội dung dài tối đa 255 ký tự.")
        String body
) {}
