package com.spring2025.vietchefs.unit.services;

import com.spring2025.vietchefs.configs.GeoapifyProperties;
import com.spring2025.vietchefs.models.entity.Address;
import com.spring2025.vietchefs.models.entity.Chef;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.repositories.AddressRepository;
import com.spring2025.vietchefs.services.impl.DistanceService;
import com.spring2025.vietchefs.services.impl.GeoapifyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GeoapifyServiceTest {
    private GeoapifyService service(String key, WebClient client) {
        return new GeoapifyService(client, new GeoapifyProperties(
                URI.create("https://api.geoapify.com/v1"), key, "vn", "vi", 5, 0.7, "drive", Duration.ofSeconds(2)));
    }

    @Test
    void encodesVietnameseSearchAndReturnsCoordinatesOnlyForPreciseSuggestions() {
        var requests = new ArrayList<URI>();
        var client = WebClient.builder().exchangeFunction(request -> {
            requests.add(request.url());
            return json("""
                    {"results":[
                      {"place_id":"exact","formatted":"12 Nguyễn Huệ, TP HCM","lat":10.7,"lon":106.7,"result_type":"building"},
                      {"place_id":"broad","formatted":"Nguyễn Huệ, TP HCM","lat":10.8,"lon":106.8,"result_type":"street"}
                    ]}
                    """);
        }).build();
        var geoapify = service("test-key", client);

        var results = geoapify.autocomplete("12 Nguyễn Huệ + &");

        assertEquals("/v1/geocode/autocomplete", requests.get(0).getPath());
        assertTrue(requests.get(0).getRawQuery().contains("text=12%20Nguy"));
        assertTrue(requests.get(0).getRawQuery().contains("%2B%20%26"));
        assertTrue(requests.get(0).getQuery().contains("filter=countrycode:vn"));
        assertTrue(requests.get(0).getQuery().contains("lang=vi"));
        assertEquals(10.7, results.get(0).latitude());
        assertNull(results.get(1).latitude());
        assertEquals(new GeoapifyService.Coordinates(10.7, 106.7),
                geoapify.resolveCoordinates(results.get(0).address(), results.get(0).latitude(), results.get(0).longitude()));
        assertEquals(1, requests.size());
    }

    @Test
    void geocodesManualEntriesWithoutAcceptingLowConfidenceLocations() {
        var response = new java.util.concurrent.atomic.AtomicReference<>("""
                {"results":[{"formatted":"Việt Nam","lat":15.0,"lon":106.0,"result_type":"country","rank":{"confidence":0.9}}]}
                """);
        var client = WebClient.builder().exchangeFunction(request -> {
            assertEquals("/v1/geocode/search", request.url().getPath());
            assertTrue(request.url().getQuery().contains("limit=1"));
            return json(response.get());
        }).build();
        var geoapify = service("test-key", client);

        assertNull(geoapify.resolveCoordinates("Việt Nam", null, null).latitude());
        response.set("""
                {"results":[{"formatted":"Nhà số 12","lat":10.8,"lon":106.7,"result_type":"building","rank":{"confidence":0.4}}]}
                """);
        assertNull(geoapify.resolveCoordinates("12 Nguyễn Huệ", null, null).longitude());
        response.set("""
                {"results":[{"formatted":"Nhà số 12","lat":10.8,"lon":106.7,"result_type":"building","rank":{"confidence":0.98}}]}
                """);
        assertEquals(new GeoapifyService.Coordinates(10.8, 106.7),
                geoapify.resolveCoordinates("12 Nguyễn Huệ", null, null));
    }

    @Test
    void missingKeyKeepsManualEntryAvailableAndRejectsInvalidCoordinates() {
        var client = WebClient.builder().exchangeFunction(request -> fail("An API key was not configured")).build();
        var geoapify = service("", client);

        assertTrue(geoapify.autocomplete("12").isEmpty());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(VchefApiException.class,
                () -> geoapify.autocomplete("Nguyễn Huệ")).getStatus());
        assertNull(geoapify.resolveCoordinates("12 Nguyễn Huệ", null, null).latitude());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(VchefApiException.class,
                () -> geoapify.resolveCoordinates("12 Nguyễn Huệ", 10.8, null)).getStatus());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(VchefApiException.class,
                () -> geoapify.calculateRoute("12 Nguyễn Huệ", null, "34 Lê Lợi", null)).getStatus());
    }

    @Test
    void routesFromChefToCustomerAndConvertsMetersAndSeconds() {
        var requests = new ArrayList<URI>();
        var client = routingClient(requests, HttpStatus.OK, """
                {"results":[{"distance":4321,"time":1200.2}]}
                """);

        var trip = new DistanceService(service("test-key", client), mock(AddressRepository.class))
                .calculateDistanceAndTime(chef(), "34 Lê Lợi", null);

        assertEquals(new BigDecimal("4.321"), trip.getDistanceKm());
        assertEquals(new BigDecimal("0.33361111"), trip.getDurationHours());
        assertEquals(3, requests.size());
        URI routing = requests.get(2);
        assertEquals("/v1/routing", routing.getPath());
        assertTrue(routing.getRawQuery().contains("waypoints=10.7%2C106.7%7C10.8%2C106.8"));
        assertTrue(routing.getQuery().contains("mode=drive"));
        assertTrue(routing.getQuery().contains("units=metric"));
        assertTrue(routing.getQuery().contains("format=json"));
        assertTrue(routing.getQuery().contains("apiKey=test-key"));
    }

    @Test
    void sameVerifiedAddressHasZeroTravel() {
        var requests = new ArrayList<URI>();
        var client = routingClient(requests, HttpStatus.OK, "{}");

        var trip = new DistanceService(service("test-key", client), mock(AddressRepository.class))
                .calculateDistanceAndTime(chef(), " 12 Nguyễn Huệ ", null);

        assertEquals(0, trip.getDistanceKm().signum());
        assertEquals(0, trip.getDurationHours().signum());
        assertEquals(1, requests.size());
    }

    @Test
    void rejectsImpreciseDestinationBeforeRouting() {
        var client = WebClient.builder().exchangeFunction(request -> {
            assertEquals("/v1/geocode/search", request.url().getPath());
            return request.url().getQuery().contains("text=12 Nguyễn Huệ")
                    ? location(10.7, 106.7)
                    : json("""
                            {"results":[{"lat":10.8,"lon":106.8,"result_type":"street","rank":{"confidence":0.98}}]}
                            """);
        }).build();
        var geoapify = service("test-key", client);

        var error = assertThrows(VchefApiException.class, () -> geoapify.calculateRoute("12 Nguyễn Huệ", null, "Lê Lợi", null));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatus());
        assertTrue(error.getMessage().contains("địa chỉ nấu ăn"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            OK | {"results":[]} | UNPROCESSABLE_ENTITY
            OK | {"results":[{"distance":500}]} | BAD_GATEWAY
            OK | {"results":[{"distance":500,"time":-1}]} | BAD_GATEWAY
            TOO_MANY_REQUESTS | {} | TOO_MANY_REQUESTS
            UNAUTHORIZED | {} | BAD_GATEWAY
            """)
    void reportsProviderFailuresWithoutUsingAFallbackRoute(HttpStatus status, String body, HttpStatus expected) {
        var client = routingClient(new ArrayList<>(), status, body);
        var geoapify = service("test-key", client);

        var error = assertThrows(VchefApiException.class, () -> geoapify.calculateRoute("12 Nguyễn Huệ", null, "34 Lê Lợi", null));

        assertEquals(expected, error.getStatus());
        assertFalse(error.getMessage().contains("test-key"));
    }

    @Test
    void usesSavedCoordinatesForBothEndsWithoutGeocoding() {
        var requests = new ArrayList<URI>();
        var addresses = mock(AddressRepository.class);
        when(addresses.findByUserIdAndIsDeletedFalse(42L)).thenReturn(List.of(
                savedAddress("Other address", 10.72, 106.65, true),
                savedAddress("34 Lê Lợi", 10.78, 106.69, true)));
        var chef = chef();
        chef.setCoordinatesResolved(true);
        var client = routingClient(requests, HttpStatus.OK, "{\"results\":[{\"distance\":4321,\"time\":1200}]}");

        var trip = new DistanceService(service("test-key", client), addresses)
                .calculateDistanceAndTime(chef, "34 Lê Lợi", 42L);

        assertEquals(new BigDecimal("4.321"), trip.getDistanceKm());
        assertEquals(List.of("/v1/routing"), requests.stream().map(URI::getPath).toList());
        assertTrue(requests.get(0).getQuery().contains("waypoints=10.76,106.71|10.78,106.69"));
        verify(addresses).findByUserIdAndIsDeletedFalse(42L);
    }

    @Test
    void geocodesOnlyTheEndWithLegacyCoordinates() {
        var requests = new ArrayList<URI>();
        var addresses = mock(AddressRepository.class);
        when(addresses.findByUserIdAndIsDeletedFalse(42L)).thenReturn(List.of(
                savedAddress("34 Lê Lợi", 10.78, 106.69, null)));
        var chef = chef();
        chef.setCoordinatesResolved(true);
        var client = routingClient(requests, HttpStatus.OK, "{\"results\":[{\"distance\":4321,\"time\":1200}]}");

        new DistanceService(service("test-key", client), addresses)
                .calculateDistanceAndTime(chef, "34 Lê Lợi", 42L);

        assertEquals(List.of("/v1/geocode/search", "/v1/routing"), requests.stream().map(URI::getPath).toList());
        assertTrue(requests.get(0).getQuery().contains("text=34 Lê Lợi"));
        assertTrue(requests.get(1).getQuery().contains("waypoints=10.76,106.71|10.8,106.8"));
    }

    @Test
    void geocodesDestinationWhenSavedAddressesDisagreeOnItsCoordinates() {
        var requests = new ArrayList<URI>();
        var addresses = mock(AddressRepository.class);
        when(addresses.findByUserIdAndIsDeletedFalse(42L)).thenReturn(List.of(
                savedAddress("34 Lê Lợi", 10.78, 106.69, true),
                savedAddress("34 Lê Lợi", 10.73, 106.71, true)));
        var chef = chef();
        chef.setCoordinatesResolved(true);
        var client = routingClient(requests, HttpStatus.OK, "{\"results\":[{\"distance\":4321,\"time\":1200}]}");

        new DistanceService(service("test-key", client), addresses)
                .calculateDistanceAndTime(chef, "34 Lê Lợi", 42L);

        assertEquals(List.of("/v1/geocode/search", "/v1/routing"), requests.stream().map(URI::getPath).toList());
        assertTrue(requests.get(1).getQuery().contains("waypoints=10.76,106.71|10.8,106.8"));
    }

    private Chef chef() {
        var chef = new Chef();
        chef.setAddress("12 Nguyễn Huệ");
        chef.setLatitude(10.76);
        chef.setLongitude(106.71);
        return chef;
    }

    private Address savedAddress(String text, double latitude, double longitude, Boolean resolved) {
        var address = new Address();
        address.setAddress(text);
        address.setLatitude(latitude);
        address.setLongitude(longitude);
        address.setCoordinatesResolved(resolved);
        return address;
    }

    private WebClient routingClient(ArrayList<URI> requests, HttpStatus status, String body) {
        return WebClient.builder().exchangeFunction(request -> {
            URI url = request.url();
            requests.add(url);
            if ("/v1/routing".equals(url.getPath())) {
                return json(status, body);
            }
            assertEquals("/v1/geocode/search", url.getPath());
            return url.getQuery().contains("text=12 Nguyễn Huệ") ? location(10.7, 106.7) : location(10.8, 106.8);
        }).build();
    }

    private Mono<ClientResponse> location(double latitude, double longitude) {
        return json("""
                {"results":[{"lat":%s,"lon":%s,"result_type":"building","rank":{"confidence":0.98}}]}
                """.formatted(latitude, longitude));
    }

    private Mono<ClientResponse> json(String body) {
        return json(HttpStatus.OK, body);
    }

    private Mono<ClientResponse> json(HttpStatus status, String body) {
        return Mono.just(ClientResponse.create(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).body(body).build());
    }
}
