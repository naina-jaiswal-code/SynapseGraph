package com.synapsegraph.identity.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.domain.AccountStatus;
import com.synapsegraph.identity.domain.Role;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.dto.LoginRequest;
import com.synapsegraph.identity.dto.RegisterRequest;
import com.synapsegraph.identity.dto.RegisterResponse;
import com.synapsegraph.identity.dto.TokenResponse;
import com.synapsegraph.identity.dto.VerifyEmailRequest;
import com.synapsegraph.identity.repository.RoleRepository;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.identity.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("AuthService")
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private RateLimitService rateLimitService;
    @Mock
    private TokenRevocationService tokenRevocationService;

    @InjectMocks
    private AuthService authService;

    private Role developerRole() {
        Role role = Role.builder().build();
        role.setId(UUID.randomUUID());
        role.setName(RoleName.DEVELOPER);
        return role;
    }

    private User activeUser(String email, String passwordHash) {
        User user = User.builder().build();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setFirstName("Test");
        user.setLastName("User");
        user.setStatus(AccountStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        Set<Role> roles = new HashSet<>();
        roles.add(developerRole());
        user.setRoles(roles);
        return user;
    }

    @Nested
    @DisplayName("register()")
    class Register {

        @Test
        @DisplayName("should register successfully when email is new")
        void shouldRegisterSuccessfully() {
            // Given
            RegisterRequest request = new RegisterRequest(
                "newuser@example.com", "Password#123", "John", "Doe", null);
            when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);
            when(roleRepository.findByName(RoleName.DEVELOPER))
                .thenReturn(Optional.of(developerRole()));
            when(passwordEncoder.encode("Password#123")).thenReturn("hashed-password");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            RegisterResponse response = authService.register(request);

            // Then
            assertThat(response.email()).isEqualTo("newuser@example.com");
            assertThat(response.status()).isEqualTo("PENDING_VERIFICATION");
            assertThat(response.message()).contains("verify");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should throw DUPLICATE_ENTITY when email already exists")
        void shouldThrowWhenEmailExists() {
            // Given
            RegisterRequest request = new RegisterRequest(
                "existing@example.com", "Password#123", "John", "Doe", null);
            when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

            // When & Then
            assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_ENTITY);
        }
    }

    @Nested
    @DisplayName("login()")
    class Login {

        @Test
        @DisplayName("should return tokens when credentials are valid and account is active")
        void shouldReturnTokensWhenValid() {
            // Given
            String email = "active@example.com";
            String rawPassword = "Password#123";
            String hashedPassword = "hashed";
            LoginRequest request = new LoginRequest(email, rawPassword);
            User user = activeUser(email, hashedPassword);

            when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(true);
            when(jwtTokenProvider.generateAccessToken(any(), anyString(), any()))
                .thenReturn("access-token");
            when(jwtTokenProvider.generateRefreshToken(any(), anyString()))
                .thenReturn("refresh-token");

            // When
            TokenResponse response = authService.login(request, "127.0.0.1");

            // Then
            assertThat(response.accessToken()).isEqualTo("access-token");
            assertThat(response.refreshToken()).isEqualTo("refresh-token");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.user().email()).isEqualTo(email);
            verify(userRepository).save(user);
        }

        @Test
        @DisplayName("should throw INVALID_CREDENTIALS when user not found")
        void shouldThrowWhenUserNotFound() {
            // Given
            LoginRequest request = new LoginRequest("nobody@example.com", "password");
            when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        }

        @Test
        @DisplayName("should throw ACCOUNT_NOT_VERIFIED when status is PENDING_VERIFICATION")
        void shouldThrowWhenNotVerified() {
            // Given
            LoginRequest request = new LoginRequest("pending@example.com", "password");
            User user = activeUser("pending@example.com", "hash");
            user.setStatus(AccountStatus.PENDING_VERIFICATION);
            when(userRepository.findByEmail("pending@example.com")).thenReturn(Optional.of(user));

            // When & Then
            assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_VERIFIED);
        }

        @Test
        @DisplayName("should throw INVALID_CREDENTIALS when password is wrong")
        void shouldThrowWhenPasswordWrong() {
            // Given
            String email = "active@example.com";
            User user = activeUser(email, "correct-hash");
            LoginRequest request = new LoginRequest(email, "wrong-password");

            when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("wrong-password", "correct-hash")).thenReturn(false);

            // When & Then
            assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
            verify(userRepository).save(user);
        }

        @Test
        @DisplayName("should lock account after 5 failed attempts")
        void shouldLockAccountAfter5Attempts() {
            // Given
            String email = "active@example.com";
            User user = activeUser(email, "correct-hash");
            user.setFailedLoginAttempts(4);
            LoginRequest request = new LoginRequest(email, "wrong-password");

            when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("wrong-password", "correct-hash")).thenReturn(false);

            // When & Then
            assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class);
            assertThat(user.isAccountLocked()).isTrue();
        }
    }

    @Nested
    @DisplayName("verifyEmail()")
    class VerifyEmail {

        @Test
        @DisplayName("should verify email when token is valid")
        void shouldVerifyWhenTokenValid() {
            // Given
            UUID tokenUuid = UUID.randomUUID();
            String token = tokenUuid.toString();
            User user = activeUser("user@example.com", "hash");
            user.setStatus(AccountStatus.PENDING_VERIFICATION);
            user.setEmailVerificationToken(tokenUuid);
            user.setEmailVerificationExpiresAt(Instant.now().plusSeconds(3600));

            when(userRepository.findByEmailVerificationToken(token))
                .thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenReturn(user);

            // When
            authService.verifyEmail(new VerifyEmailRequest(token));

            // Then
            assertThat(user.isActive()).isTrue();
            assertThat(user.isEmailVerified()).isTrue();
        }

        @Test
        @DisplayName("should throw TOKEN_INVALID when token not found")
        void shouldThrowWhenTokenNotFound() {
            // Given
            String token = "nonexistent-token";
            when(userRepository.findByEmailVerificationToken(token))
                .thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> authService.verifyEmail(new VerifyEmailRequest(token)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.TOKEN_INVALID);
        }

        @Test
        @DisplayName("should throw TOKEN_EXPIRED when token is expired")
        void shouldThrowWhenTokenExpired() {
            // Given
            UUID tokenUuid = UUID.randomUUID();
            String token = tokenUuid.toString();
            User user = activeUser("user@example.com", "hash");
            user.setStatus(AccountStatus.PENDING_VERIFICATION);
            user.setEmailVerificationToken(tokenUuid);
            user.setEmailVerificationExpiresAt(Instant.now().minusSeconds(60));

            when(userRepository.findByEmailVerificationToken(token))
                .thenReturn(Optional.of(user));

            // When & Then
            assertThatThrownBy(() -> authService.verifyEmail(new VerifyEmailRequest(token)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.TOKEN_EXPIRED);
        }
    }
}
