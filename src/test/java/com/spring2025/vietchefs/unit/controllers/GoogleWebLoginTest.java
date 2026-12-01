package com.spring2025.vietchefs.unit.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring2025.vietchefs.controllers.AuthController;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.responseModel.AuthenticationResponse;
import com.spring2025.vietchefs.security.GoogleLoginTokenVerifier;
import com.spring2025.vietchefs.security.VerifiedGoogleIdentity;
import com.spring2025.vietchefs.services.AuthService;
import com.spring2025.vietchefs.services.impl.GoogleWebLoginService;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GoogleWebLoginTest {
    private static final String CALLBACK = "https://api.example.test/no-auth/google/callback";
    private final AuthService authService = mock(AuthService.class);
    private final GoogleLoginTokenVerifier verifier = mock(GoogleLoginTokenVerifier.class);
    private final AuthController controller = new AuthController(authService, null, new GoogleWebLoginService(
            testRedis(), new ObjectMapper(), testGoogleClient(), verifier, authService,
            "web-client-id", "web-client-secret", CALLBACK));

    @Test
    void redirectsDirectlyToAppAndIssuesASessionOnlyForTheOriginalFlowKey() {
        var start = controller.startGoogleWebLogin().getBody();
        assertNotNull(start);
        var query = UriComponentsBuilder.fromUriString(start.authorizationUrl()).build().getQueryParams();
        assertEquals("web-client-id", query.getFirst("client_id"));
        assertEquals(start.state(), query.getFirst("state"));
        assertEquals("S256", query.getFirst("code_challenge_method"));
        assertTrue(start.authorizationUrl().contains("redirect_uri=https%3A%2F%2Fapi.example.test%2Fno-auth%2Fgoogle%2Fcallback"));
        assertFalse(start.authorizationUrl().contains(start.flowKey()));

        var identity = new VerifiedGoogleIdentity("google-subject", "user@gmail.com", null, null, null);
        when(verifier.verify("test-id-token")).thenReturn(googleIdentity(query.getFirst("nonce")));
        var session = new AuthenticationResponse("app-access", "app-refresh", "VietChef User");
        when(authService.authenticateWithVerifiedGoogle(identity, "push-token")).thenReturn(session);

        var redirect = controller.googleWebCallback(start.state(), "authorization-code", null);
        assertEquals(HttpStatus.SEE_OTHER, redirect.getStatusCode());
        assertNull(redirect.getBody());
        assertEquals("no-store", redirect.getHeaders().getCacheControl());
        assertEquals("vietchef:///screen/google-callback?state=" + start.state(),
                redirect.getHeaders().getLocation().toString());
        verifyNoInteractions(authService);
        assertEquals(HttpStatus.GONE, assertThrows(VchefApiException.class, () -> complete(start.state())).getStatus());
        assertEquals(session, complete(start.flowKey()));
        assertEquals(HttpStatus.GONE, assertThrows(VchefApiException.class, () -> complete(start.flowKey())).getStatus());
        var replay = controller.googleWebCallback(start.state(), "authorization-code", null);
        assertEquals(HttpStatus.SEE_OTHER, replay.getStatusCode());
        assertEquals("vietchef:///screen/google-callback", replay.getHeaders().getLocation().toString());
        verify(verifier, times(1)).verify("test-id-token");
    }

    @Test
    void returnsToAppOnCancellationOrInvalidNonceWithoutCreatingASession() {
        var first = controller.startGoogleWebLogin().getBody();
        assertNotNull(first);
        assertEquals(HttpStatus.SEE_OTHER, controller.googleWebCallback(first.state(), null, "access_denied").getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(VchefApiException.class, () -> complete(first.flowKey())).getStatus());
        verifyNoInteractions(verifier);

        var second = controller.startGoogleWebLogin().getBody();
        assertNotNull(second);
        when(verifier.verify("test-id-token")).thenReturn(googleIdentity("wrong-nonce"));
        assertEquals(HttpStatus.SEE_OTHER, controller.googleWebCallback(second.state(), "authorization-code", null).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(VchefApiException.class, () -> complete(second.flowKey())).getStatus());
        verifyNoInteractions(authService);
    }

    private AuthenticationResponse complete(String key) {
        return controller.completeGoogleWebLogin(new GoogleWebLoginService.CompleteRequest(key, "push-token")).getBody();
    }

    private Jwt googleIdentity(String nonce) {
        return Jwt.withTokenValue("test-id-token")
                .header("alg", "RS256")
                .subject("google-subject")
                .claim("email", "user@gmail.com")
                .claim("nonce", nonce)
                .build();
    }

    private WebClient testGoogleClient() {
        return WebClient.builder().exchangeFunction(request -> {
            assertEquals(HttpMethod.POST, request.method());
            assertEquals("https://oauth2.googleapis.com/token", request.url().toString());
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body("{\"id_token\":\"test-id-token\",\"access_token\":\"unused\"}")
                    .build());
        }).build();
    }

    @SuppressWarnings("unchecked")
    private StringRedisTemplate testRedis() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        Map<String, String> stored = new HashMap<>();
        when(redis.opsForValue()).thenReturn(values);
        doAnswer(invocation -> stored.put(invocation.getArgument(0), invocation.getArgument(1)))
                .when(values).set(anyString(), anyString(), any(Duration.class));
        when(values.getAndDelete(anyString())).thenAnswer(invocation -> stored.remove(invocation.getArgument(0)));
        return redis;
    }
}
