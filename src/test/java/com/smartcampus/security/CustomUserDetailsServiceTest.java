package com.smartcampus.security;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadsUserByUsernameWithRoleAuthority() {
        User user = buildUser("faculty1", "faculty1@smartcampus.local", Role.FACULTY, true);
        when(userRepository.findByUsername("faculty1")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("faculty1");

        assertThat(details.getUsername()).isEqualTo("faculty1");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_FACULTY");
    }

    @Test
    void loadsUserByEmailFallback() {
        User user = buildUser("admin1", "admin1@smartcampus.local", Role.ADMIN, true);
        when(userRepository.findByUsername("admin1@smartcampus.local")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("admin1@smartcampus.local")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("admin1@smartcampus.local");

        assertThat(details.getUsername()).isEqualTo("admin1");
        assertThat(details.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void marksDisabledUserAsDisabled() {
        User user = buildUser("student1", "student1@smartcampus.local", Role.STUDENT, false);
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("student1");

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    void throwsUsernameNotFoundForUnknownIdentifier() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    private User buildUser(String username, String email, Role role, boolean enabled) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName("Test User");
        user.setPassword("$2a$10$hashedpasswordvalue");
        user.setRole(role);
        user.setEnabled(enabled);
        return user;
    }
}
