package com.smartcampus.service;

import com.smartcampus.dto.ForgotPasswordRequest;
import com.smartcampus.dto.ResetPasswordRequest;
import com.smartcampus.entity.PasswordResetToken;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ServiceUnavailableException;
import com.smartcampus.exception.TooManyRequestsException;
import com.smartcampus.repository.PasswordResetTokenRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender mailSender;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        passwordResetService = new PasswordResetService(
                userRepository, tokenRepository, passwordEncoder, mailSenderProvider);
        ReflectionTestUtils.setField(passwordResetService, "mailHost", "smtp.example.org");
        ReflectionTestUtils.setField(passwordResetService, "mailFrom", "noreply@example.org");
        ReflectionTestUtils.setField(passwordResetService, "appBaseUrl", "http://localhost:8081");
        passwordResetService.clearRateLimitsForTesting();
    }

    @Test
    void requestResetRejectsWith503WhenSmtpIsNotConfigured() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);
        ReflectionTestUtils.setField(passwordResetService, "mailHost", "");

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("admin@smartcampus.local");

        assertThatThrownBy(() -> passwordResetService.requestPasswordReset(request, "127.0.0.1"))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("SMTP");

        verify(tokenRepository, never()).save(any());
    }

    @Test
    void requestResetReturnsGenericMessageWhenEmailUnknownWithoutSendingMail() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(userRepository.findByEmailIgnoreCase("unknown@smartcampus.local")).thenReturn(Optional.empty());

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("unknown@smartcampus.local");

        String message = passwordResetService.requestPasswordReset(request, "127.0.0.1");

        assertThat(message).isEqualTo(PasswordResetService.GENERIC_RESET_MESSAGE);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void requestResetHashesTokenInvalidatesPriorTokensAndSendsMail() {
        User user = buildUser(1L, "vidya@example.edu");
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(userRepository.findByEmailIgnoreCase("vidya@example.edu")).thenReturn(Optional.of(user));
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("vidya@example.edu");

        String response = passwordResetService.requestPasswordReset(request, "127.0.0.1");

        assertThat(response).isEqualTo(PasswordResetService.GENERIC_RESET_MESSAGE);
        verify(tokenRepository).invalidateActiveTokensForUser(eq(1L), any(Instant.class));

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());

        String mailText = mailCaptor.getValue().getText();
        assertThat(mailText).contains("http://localhost:8081/forgot-password.html?token=");
        String rawToken = mailText.substring(mailText.indexOf("?token=") + 7).split("\\s+")[0];

        assertThat(tokenCaptor.getValue().getTokenHash()).hasSize(64);
        assertThat(tokenCaptor.getValue().getTokenHash()).isNotEqualTo(rawToken);
        assertThat(tokenCaptor.getValue().getTokenHash()).isEqualTo(PasswordResetService.sha256Hex(rawToken));
        assertThat(tokenCaptor.getValue().isUsed()).isFalse();
    }

    @Test
    void requestResetEnforcesRateLimitPerEmail() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(userRepository.findByEmailIgnoreCase("rate@example.edu")).thenReturn(Optional.empty());

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("rate@example.edu");

        for (int i = 0; i < 5; i++) {
            passwordResetService.requestPasswordReset(request, "10.0.0." + i);
        }

        assertThatThrownBy(() -> passwordResetService.requestPasswordReset(request, "10.0.0.99"))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessageContaining("Too many");
    }

    @Test
    void resetPasswordValidatesStrengthMatchesEncodesAndConsumesToken() {
        User user = buildUser(10L, "student@example.edu");
        String rawToken = "secure-raw-token-value";
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(PasswordResetService.sha256Hex(rawToken));
        token.setExpiresAt(Instant.now().plusSeconds(600));
        token.setUsed(false);

        ResetPasswordRequest mismatch = new ResetPasswordRequest();
        mismatch.setToken(rawToken);
        mismatch.setNewPassword("StrongPass#1");
        mismatch.setConfirmPassword("Different#1");

        assertThatThrownBy(() -> passwordResetService.resetPassword(mismatch))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("match");

        ResetPasswordRequest weak = new ResetPasswordRequest();
        weak.setToken(rawToken);
        weak.setNewPassword("weakpass");
        weak.setConfirmPassword("weakpass");

        assertThatThrownBy(() -> passwordResetService.resetPassword(weak))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("uppercase");

        when(tokenRepository.findByTokenHash(PasswordResetService.sha256Hex(rawToken))).thenReturn(Optional.of(token));

        ResetPasswordRequest valid = new ResetPasswordRequest();
        valid.setToken(rawToken);
        valid.setNewPassword("StrongPass#2026");
        valid.setConfirmPassword("StrongPass#2026");

        passwordResetService.resetPassword(valid);

        assertThat(passwordEncoder.matches("StrongPass#2026", user.getPassword())).isTrue();
        assertThat(token.isUsed()).isTrue();
        assertThat(token.getUsedAt()).isNotNull();

        // Single-use enforcement
        assertThatThrownBy(() -> passwordResetService.resetPassword(valid))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired or has already been used");
    }

    @Test
    void resetPasswordRejectsExpiredToken() {
        User user = buildUser(10L, "student@example.edu");
        String rawToken = "expired-token";
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(PasswordResetService.sha256Hex(rawToken));
        token.setExpiresAt(Instant.now().minusSeconds(30));
        token.setUsed(false);

        when(tokenRepository.findByTokenHash(PasswordResetService.sha256Hex(rawToken))).thenReturn(Optional.of(token));

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken(rawToken);
        request.setNewPassword("StrongPass#2026");
        request.setConfirmPassword("StrongPass#2026");

        assertThatThrownBy(() -> passwordResetService.resetPassword(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");
    }

    private User buildUser(Long id, String email) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setUsername("user_" + id);
        user.setEmail(email);
        user.setFullName("Campus User");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setPassword(passwordEncoder.encode("OldPass#123"));
        return user;
    }
}
