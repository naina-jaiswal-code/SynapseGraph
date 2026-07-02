package com.synapsegraph.integration.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import com.synapsegraph.integration.dto.GithubConnectRequest;
import com.synapsegraph.integration.dto.GithubSyncResponse;
import com.synapsegraph.integration.dto.IntegrationResponse;
import com.synapsegraph.integration.repository.IntegrationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class GithubIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(GithubIntegrationService.class);

    private static final String GITHUB_OAUTH_URL = "https://github.com/login/oauth/access_token";
    private static final String GITHUB_API_BASE = "https://api.github.com";

    private static final Map<String, String> LANGUAGE_TO_SKILL = Map.ofEntries(
            Map.entry("JavaScript", "JavaScript"),
            Map.entry("TypeScript", "TypeScript"),
            Map.entry("Python", "Python"),
            Map.entry("Java", "Java"),
            Map.entry("Go", "Go"),
            Map.entry("Rust", "Rust"),
            Map.entry("C++", "C++"),
            Map.entry("C", "C"),
            Map.entry("C#", "C#"),
            Map.entry("Ruby", "Ruby"),
            Map.entry("PHP", "PHP"),
            Map.entry("Swift", "Swift"),
            Map.entry("Kotlin", "Kotlin"),
            Map.entry("Scala", "Scala"),
            Map.entry("Shell", "Shell"),
            Map.entry("HTML", "HTML"),
            Map.entry("CSS", "CSS"),
            Map.entry("Dockerfile", "Docker"),
            Map.entry("SQL", "SQL")
    );

    private final IntegrationRepository integrationRepository;
    private final UserRepository userRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    private final String githubClientId;
    private final String githubClientSecret;

    public GithubIntegrationService(IntegrationRepository integrationRepository,
                                     UserRepository userRepository,
                                     ObjectMapper objectMapper,
                                     @Value("${integration.github.client-id:}") String githubClientId,
                                     @Value("${integration.github.client-secret:}") String githubClientSecret) {
        this.integrationRepository = integrationRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.githubClientId = githubClientId;
        this.githubClientSecret = githubClientSecret;
        this.restClient = RestClient.builder().build();
    }

    public IntegrationResponse connect(UUID userId, GithubConnectRequest request) {
        log.info("Connecting GitHub integration for user {}", userId);

        userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        Map<String, String> tokenRequestBody = Map.of(
                "client_id", githubClientId,
                "client_secret", githubClientSecret,
                "code", request.code()
        );

        TokenExchangeResponse tokenResponse;
        try {
            tokenResponse = restClient.post()
                    .uri(GITHUB_OAUTH_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(tokenRequestBody)
                    .retrieve()
                    .body(TokenExchangeResponse.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Failed to exchange GitHub OAuth code for access token", e);
        }

        if (tokenResponse == null || tokenResponse.accessToken() == null) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "GitHub OAuth token exchange returned no access token");
        }

        String accessToken = tokenResponse.accessToken();

        GithubUser githubUser = restClient.get()
                .uri(GITHUB_API_BASE + "/user")
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                .retrieve()
                .body(GithubUser.class);

        String username = githubUser != null ? githubUser.login() : "unknown";
        String metadata = toJson(Map.of("username", username));

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.GITHUB)
                .orElseGet(() -> Integration.builder()
                        .userId(userId)
                        .provider(IntegrationProvider.GITHUB)
                        .build());

        integration.setAccessToken(accessToken);
        integration.setMetadata(metadata);
        integration.setConnected(true);

        integration = integrationRepository.save(integration);
        log.info("GitHub integration connected for user {} (username: {})", userId, username);

        return toResponse(integration);
    }

    public GithubSyncResponse sync(UUID userId) {
        log.info("Syncing GitHub integration for user {}", userId);

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.GITHUB)
                .orElseThrow(() -> new EntityNotFoundException("GitHub integration", userId));

        if (!integration.isConnected()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "GitHub integration is not connected");
        }

        String accessToken = integration.getAccessToken();

        GithubRepo[] repos = restClient.get()
                .uri(GITHUB_API_BASE + "/user/repos?sort=updated&per_page=100")
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                .retrieve()
                .body(GithubRepo[].class);

        Set<String> languages = new LinkedHashSet<>();
        Set<String> suggestedSkills = new LinkedHashSet<>();

        if (repos != null) {
            for (GithubRepo repo : repos) {
                if (repo.language() != null && !repo.language().isBlank()) {
                    languages.add(repo.language());
                    String skill = LANGUAGE_TO_SKILL.get(repo.language());
                    if (skill != null) {
                        suggestedSkills.add(skill);
                    }
                }
            }
        }

        integration.setLastSyncedAt(Instant.now());
        integrationRepository.save(integration);

        int reposCount = repos != null ? repos.length : 0;
        log.info("GitHub sync completed for user {}: {} repos, {} languages, {} skills",
                userId, reposCount, languages.size(), suggestedSkills.size());

        return new GithubSyncResponse(
                reposCount,
                new ArrayList<>(languages),
                new ArrayList<>(suggestedSkills)
        );
    }

    public void disconnect(UUID userId) {
        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.GITHUB)
                .orElseThrow(() -> new EntityNotFoundException("GitHub integration", userId));
        integration.setConnected(false);
        integrationRepository.save(integration);
        log.info("GitHub integration disconnected for user {}", userId);
    }

    public List<IntegrationResponse> getIntegrations(UUID userId) {
        return integrationRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    private IntegrationResponse toResponse(Integration integration) {
        return new IntegrationResponse(
                integration.getId(),
                integration.getProvider().name(),
                integration.isConnected(),
                integration.getLastSyncedAt()
        );
    }

    private String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to serialize JSON", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenExchangeResponse(@JsonProperty("access_token") String accessToken) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GithubUser(@JsonProperty("login") String login) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GithubRepo(@JsonProperty("name") String name,
                     @JsonProperty("language") String language) {
    }
}
