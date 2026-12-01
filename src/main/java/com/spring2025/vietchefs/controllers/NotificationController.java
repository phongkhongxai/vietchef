package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.payload.requestModel.BroadcastNotificationRequest;
import com.spring2025.vietchefs.models.payload.requestModel.NotificationRequest;
import com.spring2025.vietchefs.models.payload.responseModel.NotificationCountResponse;
import com.spring2025.vietchefs.models.payload.responseModel.NotificationsResponse;
import com.spring2025.vietchefs.services.impl.NotificationService;
import com.spring2025.vietchefs.utils.AppConstants;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.spring2025.vietchefs.utils.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/send")
    public ResponseEntity<?> sendNotification(@RequestBody NotificationRequest request) {
        notificationService.sendPushNotification(request);
        return ResponseEntity.ok("Notification sent!");
    }

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/send-all", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BroadcastResult> sendAll(@Valid @RequestBody BroadcastNotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new BroadcastResult(notificationService.sendToAppUsers(request)));
    }

    public record BroadcastResult(int recipientCount) {}

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/my")
    public NotificationsResponse getNotiOfUser(@RequestParam(value = "pageNo", defaultValue = AppConstants.DEFAULT_PAGE_NUMBER, required = false) int pageNo,
                                               @RequestParam(value = "pageSize", defaultValue = AppConstants.DEFAULT_PAGE_SIZE, required = false) int pageSize,
                                               @RequestParam(value = "sortBy", defaultValue = "createdAt", required = false) String sortBy,
                                               @RequestParam(value = "sortDir", defaultValue = "desc", required = false) String sortDir) {
        return notificationService.getALlNotificationsOfUser(SecurityUtils.getCurrentUserId(), pageNo, pageSize, sortBy, sortDir);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/my/count")
    public ResponseEntity<NotificationCountResponse> countNotiOfUser() {
        return ResponseEntity.ok(notificationService.countUnreadNotifications(SecurityUtils.getCurrentUserId()));
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('CHEF')")
    @PutMapping("/my/all")
    public ResponseEntity<String> updateNotiReadAll() {
        notificationService.markAllAsReadByUser(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok("OKE");
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('CHEF')")
    @PutMapping("/my")
    public ResponseEntity<String> updateNotiReadIds(@RequestParam List<Long> ids) {
        notificationService.markAsReadByIds(SecurityUtils.getCurrentUserId(), ids);
        return ResponseEntity.ok("OKE");
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('CHEF')")
    @PutMapping("/my-chat")
    public ResponseEntity<String> updateChatRead() {
        notificationService.markAllChatAsReadByUser(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok("OKE");
    }
}


