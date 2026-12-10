package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.LoginRequest;
import com.smartcampus.dto.UserProfileDto;
import com.smartcampus.entity.Role;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.exception.RoleMismatchException;
import com.smartcampus.service.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void csrfEndpointIssuesTokenAndCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andReturn();

        Cookie xsrfCookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfCookie).isNotNull();
        assertThat(xsrfCookie.isHttpOnly()).isFalse();
    }

    @Test
    void loginWithValidCredentialsAndCsrfReturnsUserProfileWithoutPassword() throws Exception {
        UserProfileDto profile = new UserProfileDto(1L, "admin", "Campus Admin", "admin@smartcampus.local", Role.ADMIN);
        when(authService.login(any(LoginRequest.class), any(), any())).thenReturn(profile);

        Cookie xsrfCookie = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-pass\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist());

        UserProfileDto facultyProfile = new UserProfileDto(2L, "faculty", "Faculty Member", "faculty@smartcampus.local", Role.FACULTY);
        when(authService.login(any(LoginRequest.class), any(), any())).thenReturn(facultyProfile);

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"faculty\",\"password\":\"test-pass\",\"role\":\"FACULTY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("FACULTY"));

        UserProfileDto studentProfile = new UserProfileDto(3L, "student", "Student User", "student@smartcampus.local", Role.STUDENT);
        when(authService.login(any(LoginRequest.class), any(), any())).thenReturn(studentProfile);

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student\",\"password\":\"test-pass\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void loginWithoutCsrfReturns403Json() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-pass\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Invalid or missing CSRF token"));
    }

    @Test
    void loginWithBadCredentialsReturns401Json() throws Exception {
        when(authService.login(any(LoginRequest.class), any(), any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        Cookie xsrfCookie = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginWithMismatchedRoleReturns403Json() throws Exception {
        when(authService.login(any(LoginRequest.class), any(), any()))
                .thenThrow(new RoleMismatchException(
                        "Selected role (ADMIN) does not match your registered account role. Please select the correct role."));

        Cookie xsrfCookie = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"test-pass\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(
                        "Selected role (ADMIN) does not match your registered account role. Please select the correct role."));
    }

    @Test
    void loginWithBlankFieldsAndMissingRoleReturns400ValidationError() throws Exception {
        Cookie xsrfCookie = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.role").exists());
    }

    @Test
    @WithMockUser(username = "faculty", roles = "FACULTY")
    void meReturnsAuthenticatedUserProfile() throws Exception {
        UserProfileDto profile = new UserProfileDto(2L, "faculty", "Faculty Member", "faculty@smartcampus.local", Role.FACULTY);
        when(authService.getCurrentUser(any())).thenReturn(profile);

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("faculty"))
                .andExpect(jsonPath("$.role").value("FACULTY"));
    }

    @Test
    void meWhenUnauthenticatedReturns401Json() throws Exception {
        when(authService.getCurrentUser(any()))
                .thenThrow(new AuthenticationCredentialsNotFoundException("No active authenticated session"));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void logoutWithCsrfReturnsOk() throws Exception {
        doNothing().when(authService).logout(any(), any());
        Cookie xsrfCookie = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/logout")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));
    }

    @Test
    void logoutWithoutCsrfReturns403Json() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Invalid or missing CSRF token"));
    }

    private Cookie fetchCsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrfCookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfCookie).isNotNull();
        return xsrfCookie;
    }
}
