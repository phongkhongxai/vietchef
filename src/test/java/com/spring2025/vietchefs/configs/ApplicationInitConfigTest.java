package com.spring2025.vietchefs.configs;

import com.spring2025.vietchefs.constant.PredefinedRole;
import com.spring2025.vietchefs.models.entity.Role;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.repositories.RoleRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ApplicationInitConfigTest {
    private final RoleRepository roles = mock(RoleRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final ApplicationInitConfig config = new ApplicationInitConfig(encoder);
    private final DefaultApplicationArguments args = new DefaultApplicationArguments();

    @BeforeEach
    void returnSavedRoles() {
        when(roles.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsRolesWithoutCreatingAnAdminByDefault() throws Exception {
        config.applicationRunner(users, roles, false, "", "", "").run(args);

        verify(roles).save(argThat(role -> PredefinedRole.CUSTOMER_ROLE.equals(role.getRoleName())));
        verify(roles).save(argThat(role -> PredefinedRole.CHEF_ROLE.equals(role.getRoleName())));
        verify(roles).save(argThat(role -> PredefinedRole.ADMIN_ROLE.equals(role.getRoleName())));
        verifyNoInteractions(users, encoder);
    }

    @Test
    void createsConfiguredAdminWithEncodedPassword() throws Exception {
        String password = "test-only-password";
        when(encoder.encode(password)).thenReturn("encoded");

        config.applicationRunner(users, roles, true, "local_admin", "admin@example.com", password).run(args);

        verify(users).save(argThat(user -> "local_admin".equals(user.getUsername())
                && "encoded".equals(user.getPassword())
                && PredefinedRole.ADMIN_ROLE.equals(user.getRole().getRoleName())));
    }

    @Test
    void rejectsAnExistingNonAdminWithTheSameUsername() {
        Role customer = Role.builder().roleName(PredefinedRole.CUSTOMER_ROLE).build();
        when(users.findByUsername("local_admin")).thenReturn(Optional.of(User.builder().role(customer).build()));

        assertThrows(IllegalStateException.class, () -> config
                .applicationRunner(users, roles, true, "local_admin", "admin@example.com", "test-only-password")
                .run(args));
        verifyNoInteractions(encoder);
    }
}
