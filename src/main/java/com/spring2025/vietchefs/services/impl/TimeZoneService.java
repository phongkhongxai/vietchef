package com.spring2025.vietchefs.services.impl;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TimeZoneService {
    private final GeoapifyService geoapify;
    private final String defaultTimezone;
    private final Map<String, String> timezones = new ConcurrentHashMap<>();

    public TimeZoneService(GeoapifyService geoapify, @Value("${app.default-timezone:Asia/Ho_Chi_Minh}") String defaultTimezone) {
        this.geoapify = geoapify;
        this.defaultTimezone = ZoneId.of(defaultTimezone).getId();
    }

    public String getTimezoneFromAddress(String address) {
        if (address == null || address.isBlank()) return defaultTimezone;
        try {
            return timezones.computeIfAbsent(address.strip(),
                    key -> geoapify.timezoneFor(key).map(value -> ZoneId.of(value).getId()).orElse(defaultTimezone));
        } catch (DateTimeException | VchefApiException ex) {
            return defaultTimezone;
        }
    }

    public LocalDateTime convertBetweenTimezones(LocalDateTime localDateTime, String sourceTimezone, String targetTimezone) {
        try {
            return localDateTime.atZone(ZoneId.of(sourceTimezone))
                    .withZoneSameInstant(ZoneId.of(targetTimezone))
                    .toLocalDateTime();
        } catch (DateTimeException ex) {
            return localDateTime;
        }
    }
}
