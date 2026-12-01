package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.repositories.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/support")
public class SupportController {
    private final UserRepository users;
    private final String supportUsername;

    public SupportController(UserRepository users, @Value("${app.support.username:}") String supportUsername) {
        this.users = users;
        this.supportUsername = supportUsername.strip();
    }

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF')")
    @GetMapping(value = "/contact", produces = MediaType.APPLICATION_JSON_VALUE)
    public SupportContact contact() {
        var candidate = supportUsername.isEmpty()
                ? users.findActiveSupportAdmins(PageRequest.of(0, 1)).stream().findFirst()
                : users.findByUsername(supportUsername).filter(this::isActiveAdmin);
        User admin = candidate.orElseThrow(() ->
                new VchefApiException(HttpStatus.SERVICE_UNAVAILABLE, "Trung tâm hỗ trợ chưa có tài khoản đang hoạt động."));
        return new SupportContact(admin.getUsername(), admin.getFullName(), admin.getAvatarUrl());
    }

    private boolean isActiveAdmin(User user) {
        return !user.isDelete() && !user.isBanned() && user.isEmailVerified()
                && user.getRole() != null && "ADMIN".equals(user.getRole().getRoleName());
    }

    public record SupportContact(String username, String fullName, String avatarUrl) {}
}
