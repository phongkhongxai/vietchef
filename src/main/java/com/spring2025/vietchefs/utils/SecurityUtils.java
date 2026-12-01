package com.spring2025.vietchefs.utils;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

public class SecurityUtils {
    public static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    public static String getCurrentUsername() {
        return currentJwt().getSubject();
    }

    public static Long getCurrentUserIdIfAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof Jwt ? getCurrentUserId() : null;
    }

    public static Long getCurrentUserId() {
        Object userId = currentJwt().getClaim("userId");
        try {
            return Long.valueOf(String.valueOf(userId));
        } catch (NumberFormatException ex) {
            throw new VchefApiException(HttpStatus.FORBIDDEN, "Không tìm thấy UserId trong Token");
        }
    }

    private static Jwt currentJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new VchefApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
