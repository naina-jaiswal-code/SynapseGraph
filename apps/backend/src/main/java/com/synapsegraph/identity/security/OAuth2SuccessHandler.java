package com.synapsegraph.identity.security;

import com.synapsegraph.identity.domain.AccountStatus;
import com.synapsegraph.identity.domain.Role;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.RoleRepository;
import com.synapsegraph.identity.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2SuccessHandler.class);

    private static final String FRONTEND_REDIRECT_URL = "http://localhost:3002/auth/callback";

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public OAuth2SuccessHandler(JwtTokenProvider jwtTokenProvider,
                                UserRepository userRepository,
                                RoleRepository roleRepository) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");

        User user = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    User newUser = User.builder().build();
                    newUser.setEmail(email);
                    newUser.setPasswordHash(UUID.randomUUID().toString());
                    String[] parts = name != null ? name.split(" ", 2) : new String[]{"User", ""};
                    newUser.setFirstName(parts[0]);
                    newUser.setLastName(parts.length > 1 ? parts[1] : "");
                    newUser.setStatus(AccountStatus.ACTIVE);
                    newUser.setEmailVerifiedAt(Instant.now());
                    Role devRole = roleRepository.findByName(RoleName.DEVELOPER)
                            .orElseThrow(() -> new RuntimeException("DEVELOPER role not found"));
                    newUser.getRoles().add(devRole);
                    return userRepository.save(newUser);
                });

        UserPrincipal principal = UserPrincipal.from(user);
        List<GrantedAuthority> authorities = new ArrayList<>(principal.getAuthorities());
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), authorities);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId(), user.getEmail());

        log.info("OAuth2 login successful for user: {}", email);

        String redirectUrl = FRONTEND_REDIRECT_URL
                + "?accessToken=" + accessToken
                + "&refreshToken=" + refreshToken;
        response.sendRedirect(redirectUrl);
    }
}
