package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.services.impl.GeoapifyService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/locations")
@RequiredArgsConstructor
public class LocationController {
    private final GeoapifyService geoapify;

    @GetMapping("/autocomplete")
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    public List<GeoapifyService.AddressSuggestion> autocomplete(@RequestParam String q) {
        if (q.strip().length() > 255) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "Địa chỉ tìm kiếm dài tối đa 255 ký tự.");
        }
        return geoapify.autocomplete(q);
    }
}
