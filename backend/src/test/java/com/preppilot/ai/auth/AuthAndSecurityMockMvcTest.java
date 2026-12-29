package com.preppilot.ai.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import com.preppilot.ai.admin.AdminController;
import com.preppilot.ai.common.GlobalExceptionHandler;
import com.preppilot.ai.config.CorsConfig;
import com.preppilot.ai.config.SecurityConfig;
import com.preppilot.ai.health.HealthController;
import com.preppilot.ai.security.CustomUserDetailsService;
import com.preppilot.ai.security.JwtAuthenticationFilter;
import com.preppilot.ai.security.JwtProperties;
import com.preppilot.ai.security.JwtService;
import com.preppilot.ai.user.Role;
import com.preppilot.ai.user.User;
import com.preppilot.ai.user.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthController.class, AdminController.class, HealthController.class})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        CustomUserDetailsService.class,
        AuthService.class
})
@EnableConfigurationProperties(JwtProperties.class)
@TestPropertySource(properties = {
        "app.jwt.secret=integration-test-jwt-secret-key-at-least-32-bytes",
        "app.jwt.expiration-ms=3600000",
        "app.cors.allowed-origins=http://localhost:5173"
})
class AuthAndSecurityMockMvcTest {

    private static final String TEST_SECRET = "integration-test-jwt-secret-key-at-least-32-bytes";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    private User makeUser(String id, String fullName, String email, String rawPassword, Role role) {
        User user = new User(fullName, email, passwordEncoder.encode(rawPassword), role);
        user.setId(id);
        user.setCreatedAt(Instant.now());
        return user;
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("preppilot-ai-backend"));
    }

    @Test
    void registerCreatesStudentAndIgnoresClientSuppliedAdminRole() throws Exception {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId("u-student-1");
            user.setCreatedAt(Instant.now());
            return user;
        });

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Asha Rao",
                                  "email": "Asha@Example.com",
                                  "password": "StrongPassword123!",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("asha@example.com"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"));
    }

    @Test
    void registerReturnsBadRequestWithFieldDetailsWhenInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "A",
                                  "email": "not-an-email",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.fullName").exists())
                .andExpect(jsonPath("$.details.email").exists())
                .andExpect(jsonPath("$.details.password").exists());
    }

    @Test
    void registerReturnsConflictWhenEmailExists() throws Exception {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Asha Rao",
                                  "email": "asha@example.com",
                                  "password": "StrongPassword123!"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void loginReturnsJwtForValidCredentials() throws Exception {
        User user = makeUser("u-1", "Asha Rao", "asha@example.com", "StrongPassword123!", Role.STUDENT);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ASHA@example.com",
                                  "password": "StrongPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.id").value("u-1"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"));
    }

    @Test
    void loginReturnsUnauthorizedForWrongPassword() throws Exception {
        User user = makeUser("u-1", "Asha Rao", "asha@example.com", "StrongPassword123!", Role.STUDENT);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "asha@example.com",
                                  "password": "WrongPassword999!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meRequiresValidJwt() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meRejectsExpiredJwt() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        Instant past = Instant.now().minusSeconds(120);
        String expired = Jwts.builder()
                .subject("u-1")
                .claim("email", "asha@example.com")
                .claim("role", "STUDENT")
                .issuedAt(Date.from(past.minusSeconds(60)))
                .expiration(Date.from(past))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsUserSummaryWithValidJwt() throws Exception {
        User student = makeUser("u-1", "Asha Rao", "asha@example.com", "StrongPassword123!", Role.STUDENT);
        String token = jwtService.generateToken(student);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(student));
        when(userRepository.findById("u-1")).thenReturn(Optional.of(student));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("u-1"))
                .andExpect(jsonPath("$.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void adminOverviewEnforcesAuthenticationAndAdminRole() throws Exception {
        User student = makeUser("u-1", "Asha Rao", "asha@example.com", "StrongPassword123!", Role.STUDENT);
        User admin = makeUser("u-2", "Admin User", "admin@example.com", "AdminPass123!", Role.ADMIN);

        String studentToken = jwtService.generateToken(student);
        String adminToken = jwtService.generateToken(admin);

        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(student));
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(userRepository.count()).thenReturn(12L);
        when(userRepository.countByRole(Role.STUDENT)).thenReturn(11L);
        when(userRepository.countByRole(Role.ADMIN)).thenReturn(1L);

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/overview"))
                .andExpect(status().isUnauthorized());

        // Student -> 403
        mockMvc.perform(get("/api/admin/overview")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Admin -> 200
        mockMvc.perform(get("/api/admin/overview")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(12))
                .andExpect(jsonPath("$.studentCount").value(11))
                .andExpect(jsonPath("$.adminCount").value(1));
    }
}
