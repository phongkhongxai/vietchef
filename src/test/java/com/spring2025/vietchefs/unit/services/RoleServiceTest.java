package com.spring2025.vietchefs.unit.services;

import com.spring2025.vietchefs.models.entity.Role;
import com.spring2025.vietchefs.models.exception.ResourceNotFoundException;
import com.spring2025.vietchefs.repositories.RoleRepository;
import com.spring2025.vietchefs.services.impl.RoleServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private RoleServiceImpl roleService;

    @Test
    void getRoleNameById_WhenRoleExists_ShouldReturnRoleName() {
        Role role = new Role();
        role.setId(1L);
        role.setRoleName("ADMIN");
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));

        String result = roleService.getRoleNameById(1L);

        assertEquals("ADMIN", result);
        verify(roleRepository).findById(1L);
    }

    @Test
    void getRoleNameById_WhenRoleDoesNotExist_ShouldThrowResourceNotFoundException() {
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> roleService.getRoleNameById(99L));

        assertEquals("Role not found with id: 99", exception.getMessage());
        verify(roleRepository).findById(99L);
    }
}
