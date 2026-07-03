package com.synapsegraph.integration.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import com.synapsegraph.integration.dto.IntegrationResponse;
import com.synapsegraph.integration.dto.JiraConnectRequest;
import com.synapsegraph.integration.dto.JiraSyncResponse;
import com.synapsegraph.integration.repository.IntegrationRepository;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.profile.repository.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class JiraIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(JiraIntegrationService.class);

    private final IntegrationRepository integrationRepository;
    private final TaskRepository taskRepository;
    private final SkillRepository skillRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public JiraIntegrationService(IntegrationRepository integrationRepository,
                                   TaskRepository taskRepository,
                                   SkillRepository skillRepository,
                                   ObjectMapper objectMapper) {
        this.integrationRepository = integrationRepository;
        this.taskRepository = taskRepository;
        this.skillRepository = skillRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().build();
    }

    public IntegrationResponse connect(UUID userId, JiraConnectRequest request) {
        log.info("Connecting Jira integration for user {}", userId);

        String metadata = toJson(Map.of(
                "serverUrl", request.serverUrl(),
                "email", request.email(),
                "apiToken", request.apiToken(),
                "projectKey", request.projectKey()
        ));

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.JIRA)
                .orElseGet(() -> Integration.builder()
                        .userId(userId)
                        .provider(IntegrationProvider.JIRA)
                        .build());

        integration.setMetadata(metadata);
        integration.setConnected(true);

        integration = integrationRepository.save(integration);
        log.info("Jira integration connected for user {} (project: {})", userId, request.projectKey());

        return toResponse(integration);
    }

    public JiraSyncResponse sync(UUID userId) {
        log.info("Syncing Jira integration for user {}", userId);

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.JIRA)
                .orElseThrow(() -> new EntityNotFoundException("Jira integration", userId));

        if (!integration.isConnected()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Jira integration is not connected");
        }

        JiraMetadata meta = fromJson(integration.getMetadata(), JiraMetadata.class);

        String baseUrl = meta.serverUrl().endsWith("/")
                ? meta.serverUrl().substring(0, meta.serverUrl().length() - 1)
                : meta.serverUrl();

        JiraSearchResponse searchResponse;
        try {
            String credentials = meta.email() + ":" + meta.apiToken();
            String encodedCredentials = java.util.Base64.getEncoder()
                    .encodeToString(credentials.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            searchResponse = restClient.get()
                    .uri(baseUrl + "/rest/api/3/search?jql=project={projectKey}&maxResults=50",
                            meta.projectKey())
                    .header("Authorization", "Basic " + encodedCredentials)
                    .header("Accept", MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .body(JiraSearchResponse.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Failed to fetch issues from Jira API", e);
        }

        int issuesImported = 0;
        int tasksCreated = 0;

        if (searchResponse != null && searchResponse.issues() != null) {
            for (JiraIssue issue : searchResponse.issues()) {
                issuesImported++;

                String title = issue.fields().summary() != null
                        ? issue.fields().summary()
                        : issue.key();
                String description = extractDescriptionText(issue.fields().description());
                if (description == null || description.isBlank()) {
                    description = "Imported from Jira: " + issue.key();
                }

                Task task = Task.builder()
                        .title(title)
                        .description(description)
                        .status(TaskStatus.OPEN)
                        .createdBy(userId)
                        .externalRef(issue.key())
                        .externalSource("JIRA")
                        .build();
                taskRepository.save(task);
                tasksCreated++;
            }
        }

        integration.setLastSyncedAt(Instant.now());
        integrationRepository.save(integration);

        log.info("Jira sync completed for user {}: {} issues imported, {} tasks created",
                userId, issuesImported, tasksCreated);

        return new JiraSyncResponse(issuesImported, tasksCreated);
    }

    public void disconnect(UUID userId) {
        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.JIRA)
                .orElseThrow(() -> new EntityNotFoundException("Jira integration", userId));
        integration.setConnected(false);
        integrationRepository.save(integration);
        log.info("Jira integration disconnected for user {}", userId);
    }

    private IntegrationResponse toResponse(Integration integration) {
        return new IntegrationResponse(
                integration.getId(),
                integration.getProvider().name(),
                integration.isConnected(),
                integration.getLastSyncedAt()
        );
    }

    private String extractDescriptionText(JsonNode description) {
        if (description == null || description.isNull()) {
            return "";
        }
        if (description.isTextual()) {
            return description.asText();
        }
        StringBuilder sb = new StringBuilder();
        extractTextFromNode(description, sb);
        return sb.toString().trim();
    }

    private void extractTextFromNode(JsonNode node, StringBuilder sb) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isTextual()) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(node.asText());
            return;
        }
        JsonNode text = node.get("text");
        if (text != null && text.isTextual()) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(text.asText());
        }
        JsonNode content = node.get("content");
        if (content != null && content.isArray()) {
            for (JsonNode child : content) {
                extractTextFromNode(child, sb);
            }
        }
    }

    private String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to serialize JSON", e);
        }
    }

    private <T> T fromJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to deserialize JSON", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record JiraMetadata(String serverUrl, String email, String apiToken, String projectKey) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record JiraSearchResponse(@JsonProperty("issues") List<JiraIssue> issues) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record JiraIssue(@JsonProperty("key") String key,
                     @JsonProperty("fields") JiraIssueFields fields) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record JiraIssueFields(@JsonProperty("summary") String summary,
                           @JsonProperty("description") JsonNode description) {
    }
}
