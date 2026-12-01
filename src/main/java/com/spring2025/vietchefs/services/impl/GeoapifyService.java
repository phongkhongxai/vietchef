package com.spring2025.vietchefs.services.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.spring2025.vietchefs.configs.GeoapifyProperties;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@EnableConfigurationProperties(GeoapifyProperties.class)
@RequiredArgsConstructor
public class GeoapifyService {
    private final WebClient webClient;
    private final GeoapifyProperties config;

    public List<AddressSuggestion> autocomplete(String query) {
        if (query == null || query.strip().length() < 3) return List.of();
        if (!isConfigured()) {
            throw new VchefApiException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ gợi ý địa chỉ chưa được cấu hình.");
        }
        return lookup("autocomplete", query, config.autocompleteLimit()).stream()
                .filter(place -> place.formatted() != null && !place.formatted().isBlank())
                .map(place -> new AddressSuggestion(place.placeId(), place.formatted(),
                        place.isPrecise() ? place.latitude() : null, place.isPrecise() ? place.longitude() : null))
                .toList();
    }

    public Coordinates resolveCoordinates(String address, Double latitude, Double longitude) {
        if (latitude != null || longitude != null) {
            if (!Coordinates.valid(latitude, longitude)) {
                throw new VchefApiException(HttpStatus.BAD_REQUEST, "Tọa độ địa chỉ không hợp lệ.");
            }
            return new Coordinates(latitude, longitude);
        }
        return geocode(address)
                .map(place -> new Coordinates(place.latitude(), place.longitude()))
                .orElseGet(() -> new Coordinates(null, null));
    }

    public Optional<String> timezoneFor(String address) {
        return geocode(address).map(Place::timezone).map(Timezone::name);
    }

    public Route calculateRoute(String origin, Coordinates originPoint, String destination, Coordinates destinationPoint) {
        if (!isConfigured()) {
            throw new VchefApiException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ tính tuyến đường chưa được cấu hình.");
        }
        Coordinates from = routePoint(origin, originPoint,
                "Không tìm được tọa độ chính xác của đầu bếp. Vui lòng cập nhật địa chỉ của đầu bếp.");
        boolean sameTextWithoutCoordinates = (originPoint == null || !originPoint.isValid())
                && (destinationPoint == null || !destinationPoint.isValid())
                && origin != null && destination != null && origin.strip().equalsIgnoreCase(destination.strip());
        Coordinates to = sameTextWithoutCoordinates ? from : routePoint(destination, destinationPoint,
                "Không tìm được tọa độ chính xác của địa chỉ nấu ăn. Vui lòng chọn địa chỉ cụ thể hơn.");
        if (from.equals(to)) {
            return new Route(BigDecimal.ZERO, BigDecimal.ZERO);
        }

        String waypoints = from.latitude() + "," + from.longitude() + "|" + to.latitude() + "," + to.longitude();
        var url = UriComponentsBuilder.fromUri(config.baseUrl()).pathSegment("routing")
                .queryParam("waypoints", "{waypoints}")
                .queryParam("mode", config.routingMode())
                .queryParam("units", "metric")
                .queryParam("format", "json")
                .queryParam("apiKey", "{apiKey}")
                .encode()
                .buildAndExpand(Map.of("waypoints", waypoints, "apiKey", config.apiKey().strip()))
                .toUri();
        RoutingResponse response;
        try {
            response = webClient.get().uri(url).retrieve().bodyToMono(RoutingResponse.class).block(config.timeout());
        } catch (WebClientResponseException.TooManyRequests ex) {
            throw new VchefApiException(HttpStatus.TOO_MANY_REQUESTS, "Dịch vụ tính tuyến đường đã đạt giới hạn. Vui lòng thử lại sau.");
        } catch (RuntimeException ex) {
            throw new VchefApiException(HttpStatus.BAD_GATEWAY, "Không kết nối được dịch vụ tính tuyến đường. Vui lòng thử lại.");
        }
        if (response != null && response.results() != null && response.results().isEmpty()) {
            throw new VchefApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Không tìm được tuyến đường giữa hai địa chỉ.");
        }
        Route route = response == null || response.results() == null ? null : response.results().get(0);
        if (route == null || route.distanceMeters() == null || route.durationSeconds() == null
                || route.distanceMeters().signum() < 0 || route.durationSeconds().signum() < 0) {
            throw new VchefApiException(HttpStatus.BAD_GATEWAY, "Dịch vụ tính tuyến đường trả dữ liệu không hợp lệ.");
        }
        return route;
    }

    private Coordinates routePoint(String address, Coordinates point, String errorMessage) {
        if (point != null && point.isValid()) return point;
        return geocode(address)
                .map(place -> new Coordinates(place.latitude(), place.longitude()))
                .orElseThrow(() -> new VchefApiException(HttpStatus.UNPROCESSABLE_ENTITY, errorMessage));
    }

    private Optional<Place> geocode(String address) {
        if (address == null || address.isBlank() || !isConfigured()) return Optional.empty();
        return lookup("search", address, 1).stream()
                .filter(Place::isPrecise)
                .filter(place -> place.rank() != null && place.rank().confidence() >= config.minimumConfidence())
                .findFirst();
    }

    private boolean isConfigured() {
        return config.apiKey() != null && !config.apiKey().isBlank();
    }

    private List<Place> lookup(String operation, String text, int limit) {
        var url = UriComponentsBuilder.fromUri(config.baseUrl()).pathSegment("geocode", operation)
                .queryParam("text", "{text}")
                .queryParam("filter", "countrycode:" + config.countryCode())
                .queryParam("lang", config.language())
                .queryParam("limit", limit)
                .queryParam("format", "json")
                .queryParam("apiKey", "{apiKey}")
                .encode()
                .buildAndExpand(Map.of("text", text.strip(), "apiKey", config.apiKey().strip()))
                .toUri();
        try {
            var response = webClient.get().uri(url).retrieve().bodyToMono(GeoapifyResponse.class).block(config.timeout());
            return response == null || response.results() == null ? List.of() : response.results();
        } catch (WebClientResponseException.TooManyRequests ex) {
            throw new VchefApiException(HttpStatus.TOO_MANY_REQUESTS, "Dịch vụ tìm địa chỉ đã đạt giới hạn. Vui lòng thử lại sau.");
        } catch (RuntimeException ex) {
            throw new VchefApiException(HttpStatus.BAD_GATEWAY, "Không kết nối được dịch vụ tìm địa chỉ. Vui lòng thử lại.");
        }
    }

    public record AddressSuggestion(String id, String address, Double latitude, Double longitude) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Route(@JsonProperty("distance") BigDecimal distanceMeters,
                        @JsonProperty("time") BigDecimal durationSeconds) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RoutingResponse(List<Route> results) {}

    public record Coordinates(Double latitude, Double longitude) {
        boolean isValid() {
            return valid(latitude, longitude);
        }

        private static boolean valid(Double latitude, Double longitude) {
            return latitude != null && longitude != null && Double.isFinite(latitude) && Double.isFinite(longitude)
                    && Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeoapifyResponse(List<Place> results) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Place(@JsonProperty("place_id") String placeId, String formatted,
                         @JsonProperty("lat") Double latitude, @JsonProperty("lon") Double longitude,
                         @JsonProperty("result_type") String type, Rank rank, Timezone timezone) {
        boolean isPrecise() {
            return ("building".equals(type) || "amenity".equals(type)) && Coordinates.valid(latitude, longitude);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Rank(double confidence) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Timezone(String name) {}
}
