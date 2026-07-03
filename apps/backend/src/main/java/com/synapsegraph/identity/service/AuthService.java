package com.synapsegraph.identity.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.domain.AccountStatus;
import com.synapsegraph.identity.domain.Role;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.dto.ChangePasswordRequest;
import com.synapsegraph.identity.dto.ForgotPasswordRequest;
import com.synapsegraph.identity.dto.LoginRequest;
import com.synapsegraph.identity.dto.RefreshTokenRequest;
import com.synapsegraph.identity.dto.RegisterRequest;
import com.synapsegraph.identity.dto.RegisterResponse;
import com.synapsegraph.identity.dto.ResetPasswordRequest;
import com.synapsegraph.identity.dto.TokenResponse;
import com.synapsegraph.identity.dto.UserResponse;
import com.synapsegraph.identity.dto.VerifyEmailRequest;
import com.synapsegraph.identity.repository.RoleRepository;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.identity.security.JwtTokenProvider;
import com.synapsegraph.identity.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final long ACCESS_TOKEN_EXPIRES_IN_SECONDS = 900L;
    private static final long REFRESH_TOKEN_EXPIRES_IN_SECONDS = 604800L;
    private static final Duration EMAIL_VERIFICATION_TOKEN_TTL = Duration.ofHours(24);
    private static final Duration PASSWORD_RESET_TOKEN_TTL = Duration.ofMinutes(30);
    private static final Duration ACCOUNT_LOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RateLimitService rateLimitService;
    private final TokenRevocationService tokenRevocationService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       RateLimitService rateLimitService,
                       TokenRevocationService tokenRevocationService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.rateLimitService = rateLimitService;
        this.tokenRevocationService = tokenRevocationService;
    }

    public RegisterResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENTITY, "Email already registered");
        }

        RoleName requestedRole = request.role() != null ? request.role() : RoleName.DEVELOPER;

        Role role = roleRepository.findByName(requestedRole)
                .orElseThrow(() -> new EntityNotFoundException("Role", requestedRole));

        User user = User.builder().build();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setStatus(AccountStatus.PENDING_VERIFICATION);
        user.setEmailVerificationToken(UUID.randomUUID());
        user.setEmailVerificationExpiresAt(Instant.now().plus(EMAIL_VERIFICATION_TOKEN_TTL));
        user.getRoles().add(role);

        user = userRepository.save(user);

        log.info("User registered: {}", user.getEmail());
        log.debug("Verification token for {}: {}", user.getEmail(), user.getEmailVerificationToken());

        return new RegisterResponse(
                user.getId(),
                user.getEmail(),
                user.getStatus().name(),
                "Registration successful. Please check your email to verify your account."
        );
    }

    public void verifyEmail(VerifyEmailRequest request) {
        User user = userRepository.findByEmailVerificationToken(request.token())
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID, "Invalid verification token"));

        if (user.getEmailVerificationExpiresAt() != null
                && user.getEmailVerificationExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED, "Verification token has expired");
        }

        user.verifyEmail();
        userRepository.save(user);
        log.info("Email verified for user {}", user.getEmail());
    }

    private static final int LOGIN_RATE_LIMIT = 50;
    private static final Duration LOGIN_RATE_WINDOW = Duration.ofMinutes(1);

    public TokenResponse login(LoginRequest request, String clientIp) {
        rateLimitService.checkRateLimit("login", clientIp, LOGIN_RATE_LIMIT, LOGIN_RATE_WINDOW);

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password"));

        if (user.isAccountLocked()) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED, "Account is locked. Try again later");
        }

        if (user.isPendingVerification()) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_VERIFIED, "Please verify your email first");
        }

        if (!user.isActive()) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.incrementFailedAttempts();
            if (user.getFailedLoginAttempts() >= MAX_FAILED_LOGIN_ATTEMPTS) {
                user.lockAccount(ACCOUNT_LOCK_DURATION);
            }
            userRepository.save(user);
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
        }

        user.resetFailedAttempts();
        user.setLastLoginAt(Instant.now());
        user.setLastLoginIp(clientIp);
        userRepository.save(user);

        log.info("User logged in: {}", user.getEmail());
        return generateTokens(user);
    }

    public TokenResponse refreshToken(String refreshToken) {
        if (!jwtTokenProvider.validateRefreshToken(refreshToken)) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "Invalid refresh token");
        }

        if (tokenRevocationService.isTokenRevoked(refreshToken)) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "Token has been revoked");
        }

        UUID userId = jwtTokenProvider.getUserIdFromRefreshToken(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID, "Invalid refresh token"));

        tokenRevocationService.revokeToken(refreshToken, Duration.ofSeconds(REFRESH_TOKEN_EXPIRES_IN_SECONDS));

        log.info("Refresh token rotated for user {}", user.getEmail());
        return generateTokens(user);
    }

    public void logout(String accessToken, String refreshToken) {
        if (accessToken != null && jwtTokenProvider.validateAccessToken(accessToken)) {
            tokenRevocationService.revokeToken(accessToken, Duration.ofSeconds(ACCESS_TOKEN_EXPIRES_IN_SECONDS));
        }
        if (refreshToken != null && jwtTokenProvider.validateRefreshToken(refreshToken)) {
            tokenRevocationService.revokeToken(refreshToken, Duration.ofSeconds(REFRESH_TOKEN_EXPIRES_IN_SECONDS));
        }
        log.info("User logged out");
    }

    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.email()).orElse(null);
        if (user == null) {
            return;
        }

        user.setPasswordResetToken(UUID.randomUUID());
        user.setPasswordResetExpiresAt(Instant.now().plus(PASSWORD_RESET_TOKEN_TTL));
        userRepository.save(user);

        log.debug("Password reset requested for: {} (token: {})", user.getEmail(), user.getPasswordResetToken());
    }

    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.token())
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID, "Invalid reset token"));

        if (user.getPasswordResetExpiresAt() != null
                && user.getPasswordResetExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED, "Reset token has expired");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetExpiresAt(null);
        tokenRevocationService.revokeTokenFamily(user.getId());
        userRepository.save(user);
        log.info("Password reset completed for user {}", user.getEmail());
    }

    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        tokenRevocationService.revokeTokenFamily(user.getId());
        userRepository.save(user);
        log.info("Password changed for user {}", user.getEmail());
    }

    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        return toUserResponse(user);
    }

    public void resendVerification(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return;
        }

        if (user.isEmailVerified()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Email is already verified");
        }

        user.setEmailVerificationToken(UUID.randomUUID());
        user.setEmailVerificationExpiresAt(Instant.now().plus(EMAIL_VERIFICATION_TOKEN_TTL));
        userRepository.save(user);

        log.debug("Verification email resent for: {} (token: {})", user.getEmail(), user.getEmailVerificationToken());
    }

    private TokenResponse generateTokens(User user) {
        UserPrincipal principal = UserPrincipal.from(user);
        List<GrantedAuthority> authorities = new ArrayList<>(principal.getAuthorities());
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), authorities);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId(), user.getEmail());
        return new TokenResponse(accessToken, refreshToken, ACCESS_TOKEN_EXPIRES_IN_SECONDS, toUserResponse(user));
    }

    private UserResponse toUserResponse(User user) {
        List<String> roleNames = user.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                roleNames,
                user.getStatus().name()
        );
    }
}
