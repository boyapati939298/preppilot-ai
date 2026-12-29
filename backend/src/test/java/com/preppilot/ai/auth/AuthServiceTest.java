package com.preppilot.ai.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import com.preppilot.ai.auth.dto.AuthResponse;
import com.preppilot.ai.auth.dto.LoginRequest;
import com.preppilot.ai.auth.dto.RegisterRequest;
import com.preppilot.ai.common.ApiException;
import com.preppilot.ai.security.CustomUserDetails;
import com.preppilot.ai.security.JwtProperties;
import com.preppilot.ai.security.JwtService;
import com.preppilot.ai.user.Role;
import com.preppilot.ai.user.User;
import com.preppilot.ai.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes-long";

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthenticationManager authenticationManager;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(new JwtProperties(SECRET, 3_600_000));
        authenticationManager = mock(AuthenticationManager.class);
        authService = new AuthService(userRepository, passwordEncoder, jwtService, authenticationManager);
    }

    @Test
    void registerCreatesStudentWithHashedPasswordAndNormalizedEmail() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId("u-1");
            user.setCreatedAt(Instant.now());
            return user;
        });

        AuthResponse response = authService.register(
                new RegisterRequest("  Asha Rao  ", "  Asha@Example.COM ", "StrongPass123!")
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getFullName()).isEqualTo("Asha Rao");
        assertThat(saved.getEmail()).isEqualTo("asha@example.com");
        assertThat(saved.getRole()).isEqualTo(Role.STUDENT);
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPass123!");
        assertThat(passwordEncoder.matches("StrongPass123!", saved.getPasswordHash())).isTrue();

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInMs()).isEqualTo(3_600_000);
        assertThat(response.user().email()).isEqualTo("asha@example.com");
        assertThat(response.user().role()).isEqualTo(Role.STUDENT);
        assertThat(jwtService.isValid(response.token())).isTrue();
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Asha Rao", "ASHA@example.com", "StrongPass123!")
        ))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginAuthenticatesNormalizedEmailAndReturnsJwt() {
        User existing = new User("Asha Rao", "asha@example.com", passwordEncoder.encode("StrongPass123!"), Role.STUDENT);
        existing.setId("u-1");
        CustomUserDetails details = new CustomUserDetails(existing);
        Authentication authenticated = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authenticated);

        AuthResponse response = authService.login(new LoginRequest("  ASHA@Example.com ", "StrongPass123!"));

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("asha@example.com");

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().id()).isEqualTo("u-1");
        assertThat(jwtService.isValid(response.token())).isTrue();
    }

    @Test
    void loginPropagatesBadCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("asha@example.com", "wrong-pass")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void getCurrentUserReturnsNotFoundIfDeleted() {
        User existing = new User("Asha Rao", "asha@example.com", "hash", Role.STUDENT);
        existing.setId("u-deleted");
        when(userRepository.findById("u-deleted")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getCurrentUser(new CustomUserDetails(existing)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
