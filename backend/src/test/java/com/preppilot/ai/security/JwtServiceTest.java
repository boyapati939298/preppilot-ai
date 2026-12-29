package com.preppilot.ai.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import com.preppilot.ai.user.Role;
import com.preppilot.ai.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes-long";
    private static final String OTHER_SECRET = "another-secret-key-that-is-at-least-32-bytes-long";

    private User sampleUser(Role role) {
        User user = new User("Asha Rao", "asha@example.com", "hashed", role);
        user.setId("user-123");
        return user;
    }

    @Test
    void generatesAndValidatesTokenWithClaims() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60_000));
        User user = sampleUser(Role.STUDENT);

        String token = service.generateToken(user);

        assertThat(service.isValid(token)).isTrue();
        assertThat(service.extractEmail(token)).isEqualTo("asha@example.com");

        Claims claims = service.parseClaims(token);
        assertThat(claims.getSubject()).isEqualTo("user-123");
        assertThat(claims.get("role", String.class)).isEqualTo("STUDENT");
        assertThat(claims.getExpiration()).isAfter(new Date());
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60_000));
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Instant past = Instant.now().minusSeconds(120);

        String expiredToken = Jwts.builder()
                .subject("user-123")
                .claim("email", "asha@example.com")
                .claim("role", "STUDENT")
                .issuedAt(Date.from(past.minusSeconds(60)))
                .expiration(Date.from(past))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        assertThat(service.isValid(expiredToken)).isFalse();
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtService issuer = new JwtService(new JwtProperties(SECRET, 60_000));
        JwtService verifier = new JwtService(new JwtProperties(OTHER_SECRET, 60_000));

        String token = issuer.generateToken(sampleUser(Role.STUDENT));

        assertThat(verifier.isValid(token)).isFalse();
    }

    @Test
    void rejectsTamperedPayload() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60_000));
        String token = service.generateToken(sampleUser(Role.STUDENT));
        String[] parts = token.split("\\.");
        // Alter the signature portion
        String tamperedSig = parts[2].endsWith("a") ? parts[2].substring(0, parts[2].length() - 1) + "b"
                : parts[2].substring(0, parts[2].length() - 1) + "a";
        String tampered = parts[0] + "." + parts[1] + "." + tamperedSig;

        assertThat(service.isValid(tampered)).isFalse();
    }

    @Test
    void rejectsMalformedOrBlankTokens() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60_000));
        assertThat(service.isValid("not-a-jwt")).isFalse();
        assertThat(service.isValid("")).isFalse();
        assertThat(service.isValid("   ")).isFalse();
        assertThat(service.isValid(null)).isFalse();
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 60_000)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32");
    }

    @Test
    void rejectsNonPositiveExpiration() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties(SECRET, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
        assertThatThrownBy(() -> new JwtService(new JwtProperties(SECRET, -500)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }
}
