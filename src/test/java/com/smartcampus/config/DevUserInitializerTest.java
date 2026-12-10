package com.smartcampus.config;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevUserInitializerTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void skipsUsersWhenEnvironmentPasswordsAreBlank() {
        DevUserInitializer initializer = new DevUserInitializer(userRepository, passwordEncoder);
        ReflectionTestUtils.setField(initializer, "adminPassword", "");
        ReflectionTestUtils.setField(initializer, "facultyPassword", "   ");
        ReflectionTestUtils.setField(initializer, "studentPassword", null);

        initializer.run();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void seedsUsersWithBcryptPasswordsWhenConfigured() {
        DevUserInitializer initializer = new DevUserInitializer(userRepository, passwordEncoder);
        ReflectionTestUtils.setField(initializer, "adminPassword", "dev-admin-pass");
        ReflectionTestUtils.setField(initializer, "facultyPassword", "dev-faculty-pass");
        ReflectionTestUtils.setField(initializer, "studentPassword", "");

        when(userRepository.existsByUsername("admin")).thenReturn(false);
        when(userRepository.existsByEmail("admin@smartcampus.local")).thenReturn(false);
        when(userRepository.existsByUsername("faculty")).thenReturn(false);
        when(userRepository.existsByEmail("faculty@smartcampus.local")).thenReturn(false);

        initializer.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(captor.capture());

        List<User> saved = captor.getAllValues();
        assertThat(saved).extracting(User::getRole).containsExactly(Role.ADMIN, Role.FACULTY);
        assertThat(saved.get(0).getPassword()).isNotEqualTo("dev-admin-pass");
        assertThat(passwordEncoder.matches("dev-admin-pass", saved.get(0).getPassword())).isTrue();
        assertThat(passwordEncoder.matches("dev-faculty-pass", saved.get(1).getPassword())).isTrue();
    }
}
