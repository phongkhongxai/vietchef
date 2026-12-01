package com.spring2025.vietchefs.configs;


import com.spring2025.vietchefs.constant.PredefinedRole;
import com.spring2025.vietchefs.models.entity.Role;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.repositories.RoleRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class ApplicationInitConfig {

    private final PasswordEncoder passwordEncoder;

    @Bean
    ApplicationRunner applicationRunner(UserRepository userRepository, RoleRepository roleRepository,
                                        @Value("${app.bootstrap.admin.enabled:false}") boolean createAdmin,
                                        @Value("${app.bootstrap.admin.username:}") String username,
                                        @Value("${app.bootstrap.admin.email:}") String email,
                                        @Value("${app.bootstrap.admin.password:}") String password) {
        return args -> {
            ensureRole(roleRepository, PredefinedRole.CUSTOMER_ROLE);
            ensureRole(roleRepository, PredefinedRole.CHEF_ROLE);
            Role adminRole = ensureRole(roleRepository, PredefinedRole.ADMIN_ROLE);
            if (!createAdmin) {
                return;
            }
            if (username.isBlank() || email.isBlank() || password.isBlank() || password.length() < 12) {
                throw new IllegalStateException("Admin bootstrap requires a username, an email and a password of at least 12 characters.");
            }
            var existingUser = userRepository.findByUsername(username);
            if (existingUser.isPresent()) {
                if (!PredefinedRole.ADMIN_ROLE.equals(existingUser.get().getRole().getRoleName())) {
                    throw new IllegalStateException("Admin bootstrap username is already in use by another role.");
                }
                return;
            }
            if (userRepository.findByEmail(email).isPresent()) {
                throw new IllegalStateException("Admin bootstrap email is already in use.");
            }
            userRepository.save(User.builder()
                    .username(username)
                    .password(passwordEncoder.encode(password))
                    .fullName("Administrator")
                    .email(email)
                    .dob(LocalDate.of(1990, 1, 1))
                    .gender("OTHER")
                    .role(adminRole)
                    .isPremium(false)
                    .isDelete(false)
                    .isBanned(false)
                    .emailVerified(true)
                    .build());
            log.info("Bootstrap admin account created");
        };
    }

    private Role ensureRole(RoleRepository roleRepository, String roleName) {
        return roleRepository.findByRoleName(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder().roleName(roleName).build()));
    }
}
