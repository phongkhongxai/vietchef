package com.spring2025.vietchefs.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties(prefix = "geoapify")
public record GeoapifyProperties(
        URI baseUrl,
        String apiKey,
        String countryCode,
        String language,
        int autocompleteLimit,
        double minimumConfidence,
        String routingMode,
        Duration timeout
) {}
