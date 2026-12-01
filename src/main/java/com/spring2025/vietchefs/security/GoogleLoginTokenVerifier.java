package com.spring2025.vietchefs.security;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class GoogleLoginTokenVerifier {
    private static final String GOOGLE_JWKS_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private final String clientId;
    private final JwtDecoder decoder;

    public GoogleLoginTokenVerifier(@Value("${outbound.identity.client-id:}") String clientId) {
        this.clientId = clientId.strip();
        NimbusJwtDecoder googleDecoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWKS_URI).build();
        googleDecoder.setJwtValidator(validatorFor(this.clientId));
        this.decoder = googleDecoder;
    }

    public Jwt verify(String idToken) {
        if (clientId.isEmpty()) {
            throw new VchefApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google Sign-In is not configured.");
        }
        try {
            return decoder.decode(idToken);
        } catch (JwtException e) {
            throw new VchefApiException(HttpStatus.UNAUTHORIZED, "Invalid Google ID token.");
        }
    }

    static OAuth2TokenValidator<Jwt> validatorFor(String clientId) {
        OAuth2TokenValidator<Jwt> identityClaims = jwt -> {
            String issuer = jwt.getClaimAsString("iss");
            String email = jwt.getClaimAsString("email");
            boolean valid = ("https://accounts.google.com".equals(issuer) || "accounts.google.com".equals(issuer))
                    && jwt.getAudience() != null && jwt.getAudience().contains(clientId)
                    && jwt.getExpiresAt() != null && jwt.getSubject() != null && !jwt.getSubject().isBlank()
                    && email != null && !email.isBlank() && Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
            return valid ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
        return new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(), identityClaims);
    }
}
