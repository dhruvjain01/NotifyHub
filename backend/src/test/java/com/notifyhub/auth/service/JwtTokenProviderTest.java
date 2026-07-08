package com.notifyhub.auth.service;

import com.notifyhub.auth.entity.User;
import com.notifyhub.config.NotifyHubProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private User testUser;

    @BeforeEach
    void setUp() {
        NotifyHubProperties properties = new NotifyHubProperties();
        NotifyHubProperties.Jwt jwt = new NotifyHubProperties.Jwt();
        jwt.setSecret("test-secret-key-that-is-at-least-256-bits-long-for-hs256");
        jwt.setAccessExpiration(1800000L); // 30 minutes
        jwt.setRefreshExpiration(604800000L); // 7 days
        properties.setJwt(jwt);

        jwtTokenProvider = new JwtTokenProvider(properties);

        testUser = User.builder()
                .id(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))
                .email("admin@example.com")
                .password("hashed-password")
                .role("ADMIN")
                .build();
    }

    @Test
    void generateToken_shouldCreateValidJwt() {
        String token = jwtTokenProvider.generateToken(testUser);

        assertThat(token).isNotNull().isNotEmpty();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
    }

    @Test
    void generateToken_shouldContainCorrectClaims() {
        String token = jwtTokenProvider.generateToken(testUser);
        Claims claims = jwtTokenProvider.extractClaims(token);

        assertThat(claims.getSubject()).isEqualTo("admin@example.com");
        assertThat(claims.get("userId", String.class))
                .isEqualTo("550e8400-e29b-41d4-a716-446655440000");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getIssuedAt()).isNotNull();
        assertThat(claims.getExpiration()).isNotNull();
    }

    @Test
    void generateRefreshToken_shouldCreateValidJwt() {
        String token = jwtTokenProvider.generateRefreshToken(testUser);

        assertThat(token).isNotNull().isNotEmpty();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
    }

    @Test
    void generateRefreshToken_shouldHaveLongerExpiration() {
        String accessToken = jwtTokenProvider.generateToken(testUser);
        String refreshToken = jwtTokenProvider.generateRefreshToken(testUser);

        Claims accessClaims = jwtTokenProvider.extractClaims(accessToken);
        Claims refreshClaims = jwtTokenProvider.extractClaims(refreshToken);

        assertThat(refreshClaims.getExpiration()).isAfter(accessClaims.getExpiration());
    }

    @Test
    void validateToken_shouldReturnFalseForInvalidToken() {
        assertThat(jwtTokenProvider.validateToken("invalid.token.here")).isFalse();
    }

    @Test
    void validateToken_shouldReturnFalseForNullToken() {
        assertThat(jwtTokenProvider.validateToken(null)).isFalse();
    }

    @Test
    void validateToken_shouldReturnFalseForExpiredToken() {
        // Create provider with 0ms expiration to generate expired tokens
        NotifyHubProperties properties = new NotifyHubProperties();
        NotifyHubProperties.Jwt jwt = new NotifyHubProperties.Jwt();
        jwt.setSecret("test-secret-key-that-is-at-least-256-bits-long-for-hs256");
        jwt.setAccessExpiration(0L);
        jwt.setRefreshExpiration(0L);
        properties.setJwt(jwt);

        JwtTokenProvider expiredProvider = new JwtTokenProvider(properties);
        String token = expiredProvider.generateToken(testUser);

        assertThat(expiredProvider.validateToken(token)).isFalse();
    }

    @Test
    void validateToken_shouldReturnFalseForTokenSignedWithDifferentKey() {
        NotifyHubProperties properties = new NotifyHubProperties();
        NotifyHubProperties.Jwt jwt = new NotifyHubProperties.Jwt();
        jwt.setSecret("different-secret-key-that-is-at-least-256-bits-long-for-hs256");
        jwt.setAccessExpiration(1800000L);
        jwt.setRefreshExpiration(604800000L);
        properties.setJwt(jwt);

        JwtTokenProvider otherProvider = new JwtTokenProvider(properties);
        String token = otherProvider.generateToken(testUser);

        assertThat(jwtTokenProvider.validateToken(token)).isFalse();
    }

    @Test
    void extractEmail_shouldReturnUserEmail() {
        String token = jwtTokenProvider.generateToken(testUser);

        assertThat(jwtTokenProvider.extractEmail(token)).isEqualTo("admin@example.com");
    }

    @Test
    void extractUserId_shouldReturnUserUuid() {
        String token = jwtTokenProvider.generateToken(testUser);

        UUID userId = jwtTokenProvider.extractUserId(token);
        assertThat(userId).isEqualTo(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"));
    }

    @Test
    void extractClaims_shouldReturnAllClaims() {
        String token = jwtTokenProvider.generateToken(testUser);
        Claims claims = jwtTokenProvider.extractClaims(token);

        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("admin@example.com");
        assertThat(claims.get("userId")).isEqualTo("550e8400-e29b-41d4-a716-446655440000");
        assertThat(claims.get("role")).isEqualTo("ADMIN");
    }
}
