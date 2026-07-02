package com.synapsegraph.identity.security;

import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtTokenProvider")
class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    private static final String ACCESS_SECRET = "test-access-secret-at-least-48-characters-long-xxx";
    private static final String REFRESH_SECRET = "test-refresh-secret-at-least-48-characters-long-xx";

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(
            ACCESS_SECRET, REFRESH_SECRET, 15, 7
        );
    }

    @Test
    @DisplayName("should generate a valid access token")
    void shouldGenerateValidAccessToken() {
        // Given
        UUID userId = UUID.randomUUID();
        Collection<org.springframework.security.core.GrantedAuthority> authorities =
            List.of(() -> "ROLE_DEVELOPER");

        // When
        String token = tokenProvider.generateAccessToken(userId, "user@example.com", authorities);

        // Then
        assertThat(token).isNotNull().isNotEmpty();
        assertThat(tokenProvider.validateAccessToken(token)).isTrue();
    }

    @Test
    @DisplayName("should generate a valid refresh token")
    void shouldGenerateValidRefreshToken() {
        // Given
        UUID userId = UUID.randomUUID();

        // When
        String token = tokenProvider.generateRefreshToken(userId, "user@example.com");

        // Then
        assertThat(token).isNotNull().isNotEmpty();
        assertThat(tokenProvider.validateRefreshToken(token)).isTrue();
    }

    @Test
    @DisplayName("should extract userId from access token")
    void shouldExtractUserIdFromAccessToken() {
        // Given
        UUID userId = UUID.randomUUID();
        Collection<org.springframework.security.core.GrantedAuthority> authorities =
            List.of(() -> "ROLE_DEVELOPER");

        // When
        String token = tokenProvider.generateAccessToken(userId, "user@example.com", authorities);
        UUID extractedId = tokenProvider.getUserIdFromAccessToken(token);

        // Then
        assertThat(extractedId).isEqualTo(userId);
    }

    @Test
    @DisplayName("should extract userId from refresh token")
    void shouldExtractUserIdFromRefreshToken() {
        // Given
        UUID userId = UUID.randomUUID();

        // When
        String token = tokenProvider.generateRefreshToken(userId, "user@example.com");
        UUID extractedId = tokenProvider.getUserIdFromRefreshToken(token);

        // Then
        assertThat(extractedId).isEqualTo(userId);
    }

    @Test
    @DisplayName("should reject invalid access token")
    void shouldRejectInvalidAccessToken() {
        assertThat(tokenProvider.validateAccessToken("invalid-token")).isFalse();
    }

    @Test
    @DisplayName("should reject invalid refresh token")
    void shouldRejectInvalidRefreshToken() {
        assertThat(tokenProvider.validateRefreshToken("invalid-token")).isFalse();
    }

    @Test
    @DisplayName("should reject access token signed with refresh key")
    void shouldRejectAccessTokenWithWrongKey() {
        // Given
        UUID userId = UUID.randomUUID();
        String token = tokenProvider.generateRefreshToken(userId, "user@example.com");

        // Then — refresh token should not validate as access token
        assertThat(tokenProvider.validateAccessToken(token)).isFalse();
    }
}
