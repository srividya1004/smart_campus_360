package com.smartcampus.service;

import com.smartcampus.dto.LoginRequest;
import com.smartcampus.dto.UserProfileDto;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.exception.RoleMismatchException;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityContextRepository securityContextRepository;

    @InjectMocks
    private AuthService authService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginAuthenticatesAndPersistsSecurityContextInRepository() {
        LoginRequest request = new LoginRequest();
        request.setUsername(" admin ");
        request.setPassword("secret");
        request.setRole(Role.ADMIN);

        Authentication auth = UsernamePasswordAuthenticationToken.authenticated("admin", null, java.util.List.of());
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);

        User user = new User();
        user.setUsername("admin");
        user.setEmail("admin@smartcampus.local");
        user.setFullName("Campus Admin");
        user.setRole(Role.ADMIN);
        user.setDepartment("Computer Science");
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();

        UserProfileDto profile = authService.login(request, servletRequest, servletResponse);

        assertThat(profile.getUsername()).isEqualTo("admin");
        assertThat(profile.getRole()).isEqualTo(Role.ADMIN);
        assertThat(profile.getDepartment()).isEqualTo("Computer Science");
        verify(securityContextRepository).saveContext(any(SecurityContext.class), eq(servletRequest), eq(servletResponse));
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(auth);
    }

    @Test
    void loginRejectsMismatchedRoleClearsContextAndInvalidatesExistingSession() {
        LoginRequest request = new LoginRequest();
        request.setUsername("student1");
        request.setPassword("secret");
        request.setRole(Role.ADMIN);

        Authentication auth = UsernamePasswordAuthenticationToken.authenticated("student1", null, java.util.List.of());
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);

        User user = new User();
        user.setUsername("student1");
        user.setEmail("student1@smartcampus.local");
        user.setFullName("Student User");
        user.setRole(Role.STUDENT);
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.getSession(true);
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(() -> authService.login(request, servletRequest, servletResponse))
                .isInstanceOf(RoleMismatchException.class)
                .hasMessageContaining("does not match");

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(servletRequest.getSession(false)).isNull();
        verify(securityContextRepository, never()).saveContext(any(SecurityContext.class), any(), any());
    }

    @Test
    void getCurrentUserThrowsWhenUnauthenticated() {
        assertThatThrownBy(() -> authService.getCurrentUser(null))
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void logoutClearsSecurityContextAndInvalidatesSession() {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.getSession(true);
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("admin", null, java.util.List.of())
        );

        authService.logout(servletRequest, servletResponse);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(servletRequest.getSession(false)).isNull();
    }

    @Test
    void loginPropagatesBadCredentialsWithoutSavingContext() {
        LoginRequest request = new LoginRequest();
        request.setUsername("unknown");
        request.setPassword("wrong-pass");
        request.setRole(Role.STUDENT);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();

        assertThatThrownBy(() -> authService.login(request, servletRequest, servletResponse))
                .isInstanceOf(BadCredentialsException.class);

        verify(securityContextRepository, never()).saveContext(any(SecurityContext.class), any(), any());
    }
}
