package com.spring2025.vietchefs.services.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.responseModel.AuthenticationResponse;
import com.spring2025.vietchefs.security.GoogleLoginTokenVerifier;
import com.spring2025.vietchefs.security.VerifiedGoogleIdentity;
import com.spring2025.vietchefs.services.AuthService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

@Service
public class GoogleWebLoginService {
    private static final Logger LOG = LoggerFactory.getLogger(GoogleWebLoginService.class);
    private static final URI APP_CALLBACK = URI.create("vietchef:///screen/google-callback");
    private static final String FLOW_KEY_PATTERN = "[A-Za-z0-9_-]{43}";
    private static final String STATE_PREFIX = "google:web:state:";
    private static final String RESULT_PREFIX = "google:web:result:";
    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final Duration RESULT_TTL = Duration.ofMinutes(2);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final WebClient webClient;
    private final GoogleLoginTokenVerifier tokenVerifier;
    private final AuthService authService;
    private final String clientId;
    private final String clientSecret;
    private final String callbackUri;

    public GoogleWebLoginService(StringRedisTemplate redis, ObjectMapper objectMapper, WebClient webClient,
                                 GoogleLoginTokenVerifier tokenVerifier, AuthService authService,
                                 @Value("${outbound.identity.client-id:}") String clientId,
                                 @Value("${outbound.identity.client-secret:}") String clientSecret,
                                 @Value("${google.web.callback-uri:}") String callbackUri) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.webClient = webClient;
        this.tokenVerifier = tokenVerifier;
        this.authService = authService;
        this.clientId = clientId.strip();
        this.clientSecret = clientSecret.strip();
        this.callbackUri = callbackUri.strip();
    }

    public StartResponse start() {
        if (clientId.isBlank() || clientSecret.isBlank()
                || !callbackUri.startsWith("https://") || !callbackUri.endsWith("/no-auth/google/callback")) {
            throw new VchefApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google Sign-In is not configured.");
        }

        String state = randomValue();
        String flowKey = randomValue();
        String verifier = randomValue();
        String nonce = randomValue();
        write(STATE_PREFIX + state, new PendingFlow(resultKey(flowKey), verifier, nonce), STATE_TTL);

        String authorizationUrl = UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id", clientId)
                .queryParam("redirect_uri", "{callback}")
                .queryParam("response_type", "code")
                .queryParam("scope", "{scope}")
                .queryParam("state", state)
                .queryParam("nonce", nonce)
                .queryParam("code_challenge", hash(verifier))
                .queryParam("code_challenge_method", "S256")
                .queryParam("prompt", "select_account")
                .encode()
                .buildAndExpand(callbackUri, "openid email profile")
                .toUriString();
        return new StartResponse(authorizationUrl, state, flowKey);
    }

    public URI callback(String state, String code, String error) {
        PendingFlow pending = state != null && state.matches(FLOW_KEY_PATTERN)
                ? consume(STATE_PREFIX + state, PendingFlow.class) : null;
        if (pending == null) {
            return APP_CALLBACK;
        }

        LoginResult result = new LoginResult(null, "access_denied".equals(error));
        if (error == null && code != null && !code.isBlank()) {
            try {
                TokenResponse tokens = webClient.post()
                        .uri("https://oauth2.googleapis.com/token")
                        .body(BodyInserters.fromFormData("code", code)
                                .with("client_id", clientId)
                                .with("client_secret", clientSecret)
                                .with("redirect_uri", callbackUri)
                                .with("grant_type", "authorization_code")
                                .with("code_verifier", pending.verifier()))
                        .retrieve()
                        .bodyToMono(TokenResponse.class)
                        .block(Duration.ofSeconds(10));
                if (tokens != null && tokens.idToken() != null && !tokens.idToken().isBlank()) {
                    Jwt identity = tokenVerifier.verify(tokens.idToken());
                    if (pending.nonce().equals(identity.getClaimAsString("nonce"))) {
                        result = new LoginResult(VerifiedGoogleIdentity.from(identity), false);
                    }
                }
            } catch (RuntimeException ex) {
                LOG.warn("Google OAuth code exchange or token verification failed ({})", ex.getClass().getSimpleName());
            }
        }
        write(pending.resultKey(), result, RESULT_TTL);
        return URI.create(APP_CALLBACK + "?state=" + state);
    }

    public AuthenticationResponse complete(CompleteRequest request) {
        LoginResult result = consume(resultKey(request.flowKey()), LoginResult.class);
        if (result == null) {
            throw new VchefApiException(HttpStatus.GONE, "Google Sign-In has expired or was already completed.");
        }
        if (result.cancelled()) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "Google Sign-In was cancelled.");
        }
        if (result.identity() == null) {
            throw new VchefApiException(HttpStatus.UNAUTHORIZED, "Could not verify Google Sign-In.");
        }
        return authService.authenticateWithVerifiedGoogle(result.identity(), request.expoToken());
    }

    private void write(String key, Object payload, Duration ttl) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(payload), ttl);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not save Google Sign-In flow.", ex);
        }
    }

    private <T> T consume(String key, Class<T> type) {
        String json = redis.opsForValue().getAndDelete(key);
        if (json == null) return null;
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not read Google Sign-In flow.", ex);
        }
    }

    private static String resultKey(String flowKey) {
        return RESULT_PREFIX + hash(flowKey);
    }

    private static String randomValue() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return BASE64_URL.encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
            return BASE64_URL.encodeToString(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record StartResponse(String authorizationUrl, String state, String flowKey) {}
    public record CompleteRequest(@NotBlank @Pattern(regexp = FLOW_KEY_PATTERN) String flowKey, String expoToken) {}
    private record PendingFlow(String resultKey, String verifier, String nonce) {}
    private record LoginResult(VerifiedGoogleIdentity identity, boolean cancelled) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TokenResponse(@JsonProperty("id_token") String idToken) {}
}
