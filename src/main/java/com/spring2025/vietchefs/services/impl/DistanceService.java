package com.spring2025.vietchefs.services.impl;

import com.spring2025.vietchefs.models.entity.Chef;
import com.spring2025.vietchefs.models.payload.responseModel.DistanceResponse;
import com.spring2025.vietchefs.repositories.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class DistanceService {
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);
    private final GeoapifyService geoapify;
    private final AddressRepository addressRepository;

    public DistanceResponse calculateDistanceAndTime(Chef chef, String customerLocation, Long customerId) {
        // Older rows may contain generated coordinates. The current save path marks usable coordinates.
        GeoapifyService.Coordinates chefPoint = Boolean.TRUE.equals(chef.getCoordinatesResolved())
                ? new GeoapifyService.Coordinates(chef.getLatitude(), chef.getLongitude()) : null;
        GeoapifyService.Coordinates customerPoint = findSavedPoint(customerLocation, customerId);
        GeoapifyService.Route route = geoapify.calculateRoute(chef.getAddress(), chefPoint, customerLocation, customerPoint);
        BigDecimal distanceKm = route.distanceMeters().movePointLeft(3);
        BigDecimal durationSeconds = route.durationSeconds().setScale(0, RoundingMode.CEILING);
        BigDecimal durationHours = durationSeconds.divide(SECONDS_PER_HOUR, 8, RoundingMode.HALF_UP);
        return new DistanceResponse(distanceKm, durationHours);
    }

    private GeoapifyService.Coordinates findSavedPoint(String location, Long customerId) {
        if (customerId == null || location == null || location.isBlank()) return null;

        String address = location.strip();
        var matches = addressRepository.findByUserIdAndIsDeletedFalse(customerId).stream()
                .filter(saved -> address.equals(saved.getAddress().strip()))
                .filter(saved -> Boolean.TRUE.equals(saved.getCoordinatesResolved()))
                .map(saved -> new GeoapifyService.Coordinates(saved.getLatitude(), saved.getLongitude()))
                .filter(GeoapifyService.Coordinates::isValid)
                .distinct()
                .limit(2)
                .toList();
        return matches.size() == 1 ? matches.get(0) : null;
    }

    static BigDecimal toTravelSeconds(BigDecimal travelTimeHours) {
        return travelTimeHours.multiply(SECONDS_PER_HOUR).setScale(0, RoundingMode.HALF_UP);
    }
}
