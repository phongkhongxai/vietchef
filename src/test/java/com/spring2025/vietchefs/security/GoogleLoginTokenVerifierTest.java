package com.spring2025.vietchefs.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoogleLoginTokenVerifierTest {
    private static final String CLIENT = "vietchef-test.apps.googleusercontent.com";
    private final Instant now = Instant.now();

    @Test
    void acceptsGoogleClaimsForTheConfiguredClient() {
        assertFalse(GoogleLoginTokenVerifier.validatorFor(CLIENT)
                .validate(token("https://accounts.google.com", CLIENT, true, 10)).hasErrors());
    }

    @Test
    void rejectsWrongAudienceWrongIssuerUnverifiedEmailAndExpiredTokens() {
        var validator = GoogleLoginTokenVerifier.validatorFor(CLIENT);
        assertTrue(validator.validate(token("https://accounts.google.com", "other-client", true, 10)).hasErrors());
        assertTrue(validator.validate(token("https://example.test", CLIENT, true, 10)).hasErrors());
        assertTrue(validator.validate(token("https://accounts.google.com", CLIENT, false, 10)).hasErrors());
        assertTrue(validator.validate(token("https://accounts.google.com", CLIENT, true, -5)).hasErrors());
    }

    private Jwt token(String issuer, String audience, boolean emailVerified, long minutesUntilExpiry) {
        return Jwt.withTokenValue("synthetic-test-token")
                .header("alg", "RS256")
                .issuer(issuer)
                .subject("test-google-subject")
                .audience(List.of(audience))
                .issuedAt(now.minus(Duration.ofMinutes(20)))
                .expiresAt(now.plus(Duration.ofMinutes(minutesUntilExpiry)))
                .claim("email", "test@gmail.com")
                .claim("email_verified", emailVerified)
                .build();
    }
}
