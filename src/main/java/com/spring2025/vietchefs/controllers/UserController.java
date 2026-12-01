package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.payload.dto.BookingResponseDto;
import com.spring2025.vietchefs.models.payload.dto.UserDto;
import com.spring2025.vietchefs.models.payload.dto.WalletDto;
import com.spring2025.vietchefs.models.payload.requestModel.ChangePasswordRequest;
import com.spring2025.vietchefs.models.payload.requestModel.UserRequest;
import com.spring2025.vietchefs.models.payload.responseModel.UserResponse;
import com.spring2025.vietchefs.models.payload.responseModel.WalletPlusResponse;
import com.spring2025.vietchefs.services.AuthService;
import com.spring2025.vietchefs.services.UserService;
import com.spring2025.vietchefs.services.WalletService;
import com.spring2025.vietchefs.utils.AppConstants;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;
    private final WalletService walletService;
    private final AuthService authService;
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/profile")
    public ResponseEntity<UserDto> viewProfile() {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        return new ResponseEntity<>(bto, HttpStatus.OK);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/my-info")
    public ResponseEntity<UserDto> viewProfileV2() {
        UserDto bto = userService.getMyProfile();
        return new ResponseEntity<>(bto, HttpStatus.OK);
    }
    @GetMapping("/{username}")
    public ResponseEntity<UserResponse> getProfileByUsername(@PathVariable("username") String username) {
        UserResponse bto = userService.getProfileUserByUsername(username);
        return new ResponseEntity<>(bto, HttpStatus.OK);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/profile/my-wallet/all")
    public ResponseEntity<WalletPlusResponse> viewWalletProfileAll(
                                                                @RequestParam(value = "pageNo", defaultValue = AppConstants.DEFAULT_PAGE_NUMBER, required = false) int pageNo,
                                                                @RequestParam(value = "pageSize", defaultValue = AppConstants.DEFAULT_PAGE_SIZE, required = false) int pageSize,
                                                                @RequestParam(value = "sortBy", defaultValue = "createdAt", required = false) String sortBy,
                                                                @RequestParam(value = "sortDir", defaultValue = "desc", required = false) String sortDir) {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        WalletPlusResponse bs = walletService.getWalletByUserIdAll(bto.getId(), pageNo,  pageSize,  sortBy,  sortDir);
        return new ResponseEntity<>(bs, HttpStatus.OK);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PutMapping("/save-device-token/logout")
    public ResponseEntity<Void> saveTokenDeviceLogout() {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username ,username);
        authService.updateTokenExpo(bto.getEmail(), "default");
        return ResponseEntity.ok().build();
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/profile/my-wallet")
    public ResponseEntity<WalletDto> viewWalletProfile() {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        WalletDto bs = walletService.getWalletByUserId(bto.getId());
        return new ResponseEntity<>(bs, HttpStatus.OK);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PutMapping("/profile/my-wallet")
    public ResponseEntity<WalletDto> updateEmailWallet(@RequestParam String email) {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        WalletDto bs = walletService.updateEmailPaypalForWallet(bto.getId(), email);
        return new ResponseEntity<>(bs, HttpStatus.OK);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PostMapping("/profile/my-wallet/set-password")
    public ResponseEntity<?> setWalletPassword(@RequestParam String password) {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        WalletDto wallet = walletService.setPasswordForWallet(bto.getId(), password);
        return ResponseEntity.ok(wallet);
    }

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @GetMapping("/profile/my-wallet/has-password")
    public ResponseEntity<?> checkWalletHasPassword() {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        boolean hasPassword = walletService.checkWalletHasPassword(bto.getId());
        return ResponseEntity.ok(hasPassword);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PostMapping("/profile/my-wallet/access")
    public ResponseEntity<?> accessWallet(@RequestParam String password) {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        boolean success = walletService.accessWallet(bto.getId(), password);
        return ResponseEntity.ok(success);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PostMapping("/profile/my-wallet/forgot-wallet-password")
    public ResponseEntity<String> forgotWalletPassword() {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        return ResponseEntity.ok(walletService.forgotWalletPassword(bto.getUsername()));
    }

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PutMapping("/profile")
    public ResponseEntity<UserDto> updateMyProfile(@ModelAttribute @Valid UserRequest userDTO) {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        return ResponseEntity.ok(userService.updateProfile(bto.getId(), userDTO));
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PutMapping("/change-password")
    public ResponseEntity<String> changePassword(@RequestBody ChangePasswordRequest request) {
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();
        UserDto bto = userService.getProfileUserByUsernameOrEmail(username, username);
        userService.changePassword(bto.getId(), request);
        return ResponseEntity.ok("Password changed successfully");
    }
}
