package com.spring2025.vietchefs.security;

import org.springframework.security.oauth2.jwt.Jwt;

public record VerifiedGoogleIdentity(String subject, String email, String hostedDomain, String name, String picture) {
    public static VerifiedGoogleIdentity from(Jwt token) {
        return new VerifiedGoogleIdentity(token.getSubject(), token.getClaimAsString("email"),
                token.getClaimAsString("hd"), token.getClaimAsString("name"), token.getClaimAsString("picture"));
    }
}
