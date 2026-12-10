package com.smartcampus.config;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(1)
public class DevUserInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevUserInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.dev.admin-password:}")
    private String adminPassword;

    @Value("${app.dev.faculty-password:}")
    private String facultyPassword;

    @Value("${app.dev.student-password:}")
    private String studentPassword;

    public DevUserInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUserIfConfigured("admin", "admin@smartcampus.local", "Campus Administrator", Role.ADMIN, adminPassword);
        seedUserIfConfigured("faculty", "faculty@smartcampus.local", "Faculty Member", Role.FACULTY, facultyPassword);
        seedUserIfConfigured("student", "student@smartcampus.local", "Student User", Role.STUDENT, studentPassword);
    }

    private void seedUserIfConfigured(
            String username,
            String email,
            String fullName,
            Role role,
            String rawPassword) {

        if (rawPassword == null || rawPassword.isBlank()) {
            log.info("Skipping dev user '{}' because environment password property is not configured", username);
            return;
        }

        if (userRepository.existsByUsername(username) || userRepository.existsByEmail(email)) {
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setRole(role);
        user.setEnabled(true);
        user.setPassword(passwordEncoder.encode(rawPassword));

        userRepository.save(user);
        log.info("Initialized development user '{}' with role {}", username, role);
    }
}
