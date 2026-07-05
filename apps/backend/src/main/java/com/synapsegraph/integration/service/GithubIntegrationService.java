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
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.ProficiencyLevel;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.repository.DeveloperSkillRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import com.synapsegraph.profile.repository.SkillRepository;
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
    private final SkillRepository skillRepository;
    private final DeveloperSkillRepository developerSkillRepository;
    private final ProfileRepository profileRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    private final String githubClientId;
    private final String githubClientSecret;

    public GithubIntegrationService(IntegrationRepository integrationRepository,
                                     UserRepository userRepository,
                                     SkillRepository skillRepository,
                                     DeveloperSkillRepository developerSkillRepository,
                                     ProfileRepository profileRepository,
                                     ObjectMapper objectMapper,
                                     @Value("${integration.github.client-id:}") String githubClientId,
                                     @Value("${integration.github.client-secret:}") String githubClientSecret) {
        this.integrationRepository = integrationRepository;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.developerSkillRepository = developerSkillRepository;
        this.profileRepository = profileRepository;
        this.objectMapper = objectMapper;
        this.githubClientId = githubClientId;
        this.githubClientSecret = githubClientSecret;
        this.restClient = RestClient.builder().build();
    }

    public IntegrationResponse connect(UUID userId, GithubConnectRequest request) {
        log.info("Connecting GitHub integration for user {}", userId);

        userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        String accessToken;
        String username;

        if (isDummyCode(request.code())) {
            log.info("[DUMMY GITHUB] Using dummy data for user {}", userId);
            accessToken = "dummy-github-token";
            username = "devuser" + userId.toString().substring(0, 4);
        } else {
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

            accessToken = tokenResponse.accessToken();

            GithubUser githubUser = restClient.get()
                    .uri(GITHUB_API_BASE + "/user")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .body(GithubUser.class);

            username = githubUser != null ? githubUser.login() : "unknown";
        }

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

    private boolean isDummyCode(String code) {
        return code != null && (code.equalsIgnoreCase("dummy") || code.contains("dummy") || code.contains("DUMMY"));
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

        GithubRepo[] repos;
        if ("dummy-github-token".equals(accessToken)) {
            log.info("[DUMMY GITHUB] Returning dummy repos for user {}", userId);
            repos = new GithubRepo[]{
                    new GithubRepo("payment-api", "devuser1/payment-api", "Java"),
                    new GithubRepo("frontend-dashboard", "devuser1/frontend-dashboard", "TypeScript"),
                    new GithubRepo("ml-pipeline", "devuser1/ml-pipeline", "Python"),
                    new GithubRepo("docker-setup", "devuser1/docker-setup", "Dockerfile"),
                    new GithubRepo("react-components", "devuser1/react-components", "TypeScript"),
            };
        } else {
            repos = restClient.get()
                    .uri(GITHUB_API_BASE + "/user/repos?sort=updated&per_page=100")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .body(GithubRepo[].class);
        }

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

        List<String> importedSkills = new ArrayList<>();
        Profile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null && !suggestedSkills.isEmpty()) {
            Set<String> existingSkillNames = new java.util.HashSet<>();
            if (profile.getDeveloperSkills() != null) {
                for (DeveloperSkill ds : profile.getDeveloperSkills()) {
                    existingSkillNames.add(ds.getSkill().getName().toLowerCase());
                }
            }

            for (String skillName : suggestedSkills) {
                if (existingSkillNames.contains(skillName.toLowerCase())) continue;

                Skill skill = skillRepository.findByNameIgnoreCase(skillName).orElse(null);
                if (skill == null) continue;

                boolean alreadyHas = developerSkillRepository
                        .findByProfileIdAndSkillId(profile.getId(), skill.getId())
                        .isPresent();
                if (alreadyHas) continue;

                DeveloperSkill ds = DeveloperSkill.builder()
                        .profile(profile)
                        .skill(skill)
                        .proficiency(ProficiencyLevel.INTERMEDIATE)
                        .build();
                developerSkillRepository.save(ds);
                importedSkills.add(skillName);
            }

            if (!importedSkills.isEmpty()) {
                log.info("Auto-imported {} skills from GitHub for user {}: {}",
                        importedSkills.size(), userId, importedSkills);
            }
        }

        integration.setLastSyncedAt(Instant.now());
        integrationRepository.save(integration);

        int reposCount = repos != null ? repos.length : 0;
        log.info("GitHub sync completed for user {}: {} repos, {} languages, {} skills ({} imported)",
                userId, reposCount, languages.size(), suggestedSkills.size(), importedSkills.size());

        return new GithubSyncResponse(
                reposCount,
                new ArrayList<>(languages),
                new ArrayList<>(suggestedSkills),
                importedSkills
        );
    }

    public String createIssue(UUID userId, String repoFullName, String title, String description) {
        log.info("Creating GitHub issue for user {} in repo {}", userId, repoFullName);

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.GITHUB)
                .orElseThrow(() -> new EntityNotFoundException("GitHub integration", userId));

        if (!integration.isConnected()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "GitHub integration is not connected");
        }

        String accessToken = integration.getAccessToken();

        if ("dummy-github-token".equals(accessToken)) {
            log.info("[DUMMY GITHUB] Creating dummy issue for user {} in repo {}", userId, repoFullName);
            String repoName = repoFullName.contains("/") ? repoFullName.split("/")[1] : repoFullName;
            int dummyNumber = (int) (System.currentTimeMillis() % 1000) + 100;
            return repoName + "#" + dummyNumber;
        }

        String body = description != null ? description : title;
        if (body.length() > 65536) {
            body = body.substring(0, 65536);
        }

        try {
            Map<String, Object> issueBody = Map.of(
                    "title", title,
                    "body", body + "\n\n---\n_Created by SynapseGraph_",
                    "labels", java.util.List.of("synapsegraph")
            );

            GithubIssueResponse response = restClient.post()
                    .uri(GITHUB_API_BASE + "/repos/" + repoFullName + "/issues")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(issueBody)
                    .retrieve()
                    .body(GithubIssueResponse.class);

            if (response != null && response.number() > 0) {
                String issueRef = repoFullName.split("/")[1] + "#" + response.number();
                log.info("GitHub issue created for user {}: {} (#{})",
                        userId, repoFullName, response.number());
                return issueRef;
            }
        } catch (Exception e) {
            log.error("Failed to create GitHub issue for user {}: {}", userId, e.getMessage());
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Failed to create GitHub issue", e);
        }

        return null;
    }

    public List<GithubRepoSummary> getUserRepos(UUID userId) {
        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.GITHUB)
                .orElseThrow(() -> new EntityNotFoundException("GitHub integration", userId));

        if (!integration.isConnected()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "GitHub integration is not connected");
        }

        String accessToken = integration.getAccessToken();

        if ("dummy-github-token".equals(accessToken)) {
            log.info("[DUMMY GITHUB] Returning dummy repos for user {}", userId);
            return java.util.List.of(
                    new GithubRepoSummary("devuser1/payment-api", "payment-api", "Java"),
                    new GithubRepoSummary("devuser1/frontend-dashboard", "frontend-dashboard", "TypeScript"),
                    new GithubRepoSummary("devuser1/ml-pipeline", "ml-pipeline", "Python"),
                    new GithubRepoSummary("devuser1/docker-setup", "docker-setup", "Dockerfile"),
                    new GithubRepoSummary("devuser1/react-components", "react-components", "TypeScript")
            );
        }

        GithubRepo[] repos = restClient.get()
                .uri(GITHUB_API_BASE + "/user/repos?sort=updated&per_page=50&type=owner")
                .header("Authorization", "Bearer " + integration.getAccessToken())
                .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                .retrieve()
                .body(GithubRepo[].class);

        if (repos == null) return List.of();

        return java.util.Arrays.stream(repos)
                .map(r -> new GithubRepoSummary(r.fullName(), r.name(), r.language()))
                .toList();
    }

    public void assignIssue(UUID userId, String externalRef, String githubUsername) {
        log.info("Assigning GitHub issue {} to @{} for user {}", externalRef, githubUsername, userId);

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.GITHUB)
                .orElse(null);

        if (integration == null || !integration.isConnected()) {
            log.debug("GitHub not connected for user {} — skipping issue assignment", userId);
            return;
        }

        String accessToken = integration.getAccessToken();

        if ("dummy-github-token".equals(accessToken)) {
            log.info("[DUMMY GITHUB] Assigning issue {} to @{} for user {}", externalRef, githubUsername, userId);
            return;
        }

        String[] parts = externalRef.split("#");
        if (parts.length != 2) {
            log.warn("Cannot parse GitHub issue ref: {}", externalRef);
            return;
        }

        String repoName = parts[0];
        int issueNumber;
        try {
            issueNumber = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            log.warn("Cannot parse GitHub issue number from: {}", externalRef);
            return;
        }

        try {
            String issueUrl = GITHUB_API_BASE + "/repos/" + repoName + "/issues/" + issueNumber;
            Map<String, Object> assignBody = Map.of("assignees", java.util.List.of(githubUsername));

            restClient.patch()
                    .uri(issueUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(assignBody)
                    .retrieve()
                    .toBodilessEntity();

            log.info("GitHub issue {}#{} assigned to @{}", repoName, issueNumber, githubUsername);
        } catch (Exception e) {
            log.error("Failed to assign GitHub issue {}: {}", externalRef, e.getMessage());
        }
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
                     @JsonProperty("full_name") String fullName,
                     @JsonProperty("language") String language) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GithubIssueResponse(@JsonProperty("number") int number,
                                @JsonProperty("html_url") String htmlUrl) {
    }

    public record GithubRepoSummary(String fullName, String name, String language) {
    }
}
