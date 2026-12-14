package com.smartcampus.service;

import com.smartcampus.dto.ForgotPasswordRequest;
import com.smartcampus.dto.ResetPasswordRequest;
import com.smartcampus.entity.PasswordResetToken;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ServiceUnavailableException;
import com.smartcampus.exception.TooManyRequestsException;
import com.smartcampus.repository.PasswordResetTokenRepository;
import com.smartcampus.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    public static final String GENERIC_RESET_MESSAGE =
            "If an account with that email is registered, a password reset link has been sent.";

    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private static final Duration RATE_WINDOW = Duration.ofMinutes(15);
    private static final int MAX_REQUESTS_PER_EMAIL = 5;
    private static final int MAX_REQUESTS_PER_IP = 10;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, Deque<Instant>> emailRateBuckets = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipRateBuckets = new ConcurrentHashMap<>();

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${app.mail.from:}")
    private String mailFrom;

    @Value("${app.base-url:http://localhost:8081}")
    private String appBaseUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Transactional
    public String requestPasswordReset(ForgotPasswordRequest request, String clientIp) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String normalizedIp = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();

        enforceRateLimit(emailRateBuckets, normalizedEmail, MAX_REQUESTS_PER_EMAIL);
        enforceRateLimit(ipRateBuckets, normalizedIp, MAX_REQUESTS_PER_IP);

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        String resolvedFrom = resolveFromAddress();
        if (mailSender == null || isBlank(mailHost) || isBlank(resolvedFrom)) {
            log.warn("Password reset requested while SMTP mail configuration is incomplete (host/from missing)");
            throw new ServiceUnavailableException(
                    "Password reset email delivery is currently unavailable because SMTP mail settings are not configured. "
                            + "Set MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD, and MAIL_FROM environment variables (or contact your administrator).");
        }

        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (userOpt.isEmpty() || !userOpt.get().isEnabled()) {
            return GENERIC_RESET_MESSAGE;
        }

        User user = userOpt.get();
        Instant now = Instant.now();
        tokenRepository.invalidateActiveTokensForUser(user.getId(), now);

        String rawToken = generateSecureToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(sha256Hex(rawToken));
        resetToken.setExpiresAt(now.plus(TOKEN_TTL));
        resetToken.setUsed(false);
        tokenRepository.save(resetToken);

        String baseUrl = appBaseUrl != null && appBaseUrl.endsWith("/")
                ? appBaseUrl.substring(0, appBaseUrl.length() - 1)
                : (appBaseUrl == null || appBaseUrl.isBlank() ? "http://localhost:8081" : appBaseUrl);
        String resetLink = baseUrl + "/forgot-password.html?token=" + rawToken;

        sendResetEmail(mailSender, resolvedFrom, user.getEmail(), user.getFullName(), resetLink);
        return GENERIC_RESET_MESSAGE;
    }

    @Transactional(readOnly = true)
    public void validateResetToken(String rawToken) {
        findValidTokenOrThrow(rawToken);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("New password and confirm password do not match");
        }
        validatePasswordStrength(request.getNewPassword());

        PasswordResetToken token = findValidTokenOrThrow(request.getToken());
        User user = token.getUser();
        if (!user.isEnabled()) {
            throw new BadRequestException("This account is disabled and cannot reset its password");
        }

        Instant now = Instant.now();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        token.setUsed(true);
        token.setUsedAt(now);
        tokenRepository.save(token);
        tokenRepository.invalidateActiveTokensForUser(user.getId(), now);
    }

    private PasswordResetToken findValidTokenOrThrow(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequestException("Password reset link is missing or invalid");
        }
        String hash = sha256Hex(rawToken.trim());
        PasswordResetToken token = tokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Password reset link is invalid or has expired"));

        if (token.isUsed() || !token.getExpiresAt().isAfter(Instant.now())) {
            throw new BadRequestException("Password reset link has expired or has already been used");
        }
        return token;
    }

    private void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8 || password.length() > 100) {
            throw new BadRequestException("Password must be between 8 and 100 characters");
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch) && !Character.isWhitespace(ch));

        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            throw new BadRequestException(
                    "Password must include at least one uppercase letter, one lowercase letter, one number, and one special character");
        }
    }

    private void sendResetEmail(
            JavaMailSender mailSender,
            String fromAddress,
            String recipientEmail,
            String fullName,
            String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipientEmail);
        message.setSubject("Smart Campus 360 - Password Reset Request");
        message.setText(
                "Hello " + (fullName != null && !fullName.isBlank() ? fullName : "User") + ",\n\n"
                        + "We received a request to reset your Smart Campus 360 password.\n"
                        + "Use the single-use link below within 15 minutes to set a new password:\n\n"
                        + resetLink + "\n\n"
                        + "If you did not request a password reset, you can safely ignore this email."
        );
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Failed to deliver password reset email to {}", recipientEmail, ex);
            throw new ServiceUnavailableException(
                    "Unable to send password reset email. Please verify your SMTP configuration and try again later.");
        }
    }

    private void enforceRateLimit(Map<String, Deque<Instant>> buckets, String key, int maxRequests) {
        Instant now = Instant.now();
        Instant cutoff = now.minus(RATE_WINDOW);
        Deque<Instant> timestamps = buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                throw new TooManyRequestsException(
                        "Too many password reset requests. Please wait before trying again.");
            }
            timestamps.addLast(now);
        }
    }

    private String resolveFromAddress() {
        if (!isBlank(mailFrom)) {
            return mailFrom.trim();
        }
        return isBlank(mailUsername) ? "" : mailUsername.trim();
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    void clearRateLimitsForTesting() {
        emailRateBuckets.clear();
        ipRateBuckets.clear();
    }
}
