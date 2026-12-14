package com.smartcampus.config;

import com.smartcampus.security.RestAccessDeniedHandler;
import com.smartcampus.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            ObjectMapper objectMapper) throws Exception {

        CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokenRepository.setCookiePath("/");
        csrfTokenRepository.setHeaderName("X-XSRF-TOKEN");

        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();

        http
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .securityContext(securityContext -> securityContext
                        .securityContextRepository(securityContextRepository)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(csrfRequestHandler)
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new RestAuthenticationEntryPoint(objectMapper))
                        .accessDeniedHandler(new RestAccessDeniedHandler(objectMapper))
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/login.html",
                                "/forgot-password.html",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/error",
                                "/api/auth/login",
                                "/api/auth/logout",
                                "/api/auth/me",
                                "/api/auth/csrf",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password",
                                "/api/auth/reset-password/validate"
                        ).permitAll()
                        .requestMatchers("/academics.html", "/students.html", "/faculty.html").hasRole("ADMIN")
                        .requestMatchers("/placements.html", "/success-center.html").hasAnyRole("ADMIN", "STUDENT")
                        .requestMatchers("/attendance.html", "/timetable.html", "/examinations.html", "/notifications.html", "/leave.html", "/placement-gap.html", "/challenges.html")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/academics/student/overview")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/academics/departments", "/api/academics/sections", "/api/academics/subjects", "/api/academics/assignments", "/api/academics/enrollments")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers("/api/academics/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/students/me")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/students", "/api/students/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.POST, "/api/students", "/api/students/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/students/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/students/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/students/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/faculty/me")
                                .hasRole("FACULTY")
                        .requestMatchers(HttpMethod.GET, "/api/faculty", "/api/faculty/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/faculty", "/api/faculty/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/faculty/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/faculty/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/faculty/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/attendance", "/api/attendance/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/attendance", "/api/attendance/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.PUT, "/api/attendance/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.PATCH, "/api/attendance/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.DELETE, "/api/attendance/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/timetable", "/api/timetable/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/timetable", "/api/timetable/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/timetable/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/timetable/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/timetable/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/examinations", "/api/examinations/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/examinations", "/api/examinations/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/examinations/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/examinations/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/examinations/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/exam-results", "/api/exam-results/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/exam-results", "/api/exam-results/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.PUT, "/api/exam-results/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.PATCH, "/api/exam-results/**")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.DELETE, "/api/exam-results/**")
                                .hasRole("ADMIN")
                        .requestMatchers("/api/placements/companies", "/api/placements/companies/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/placements/drives/*/export")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/placements/drives/*/eligibility")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/placements/drives/*/apply")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/placements/drives", "/api/placements/drives/**")
                                .hasAnyRole("ADMIN", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/placements/drives", "/api/placements/drives/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/placements/drives/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/placements/drives/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/placements/drives/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/placements/applications", "/api/placements/applications/**")
                                .hasAnyRole("ADMIN", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/placements/applications", "/api/placements/applications/**")
                                .hasAnyRole("ADMIN", "STUDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/placements/applications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/placements/applications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/placements/applications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/notifications", "/api/notifications/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/notifications", "/api/notifications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/notifications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/notifications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/notifications/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/success-center/me")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/success-center/students/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/leaves", "/api/leaves/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/leaves/impact-check")
                                .hasAnyRole("FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/leaves")
                                .hasAnyRole("FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/leaves/**")
                                .hasAnyRole("FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/leaves/*/review")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/leaves/**")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.GET,
                                "/api/placement-gap/drives",
                                "/api/placement-gap/drives/*/requirements",
                                "/api/placement-gap/resources",
                                "/api/placement-gap/roles",
                                "/api/placement-gap/roles/*/questions")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.GET,
                                "/api/placement-gap/skills/me",
                                "/api/placement-gap/analyze/**",
                                "/api/placement-gap/progress/me",
                                "/api/placement-gap/assessments/me",
                                "/api/placement-gap/assessments/*")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST,
                                "/api/placement-gap/skills/me",
                                "/api/placement-gap/roles/*/assess")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/placement-gap/skills/me/**", "/api/placement-gap/progress/**")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.DELETE, "/api/placement-gap/skills/me/**")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/placement-gap/drives/*/requirements", "/api/placement-gap/resources")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/placement-gap/requirements/**", "/api/placement-gap/resources/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/placement-gap/resources/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/placement-gap/requirements/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/challenges/*/questions")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.GET,
                                "/api/challenges/dashboard/me",
                                "/api/challenges/personalized",
                                "/api/challenges/attempts/*")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET,
                                "/api/challenges",
                                "/api/challenges/topics",
                                "/api/challenges/leaderboard",
                                "/api/challenges/*")
                                .hasAnyRole("ADMIN", "FACULTY", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/challenges/*/submit")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/challenges", "/api/challenges/*/questions")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.PUT, "/api/challenges/*", "/api/challenges/questions/*")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.PATCH, "/api/challenges/*/active")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .requestMatchers(HttpMethod.DELETE, "/api/challenges/questions/*")
                                .hasAnyRole("ADMIN", "FACULTY")
                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
