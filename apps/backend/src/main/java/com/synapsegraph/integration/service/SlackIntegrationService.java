package com.synapsegraph.integration.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import com.synapsegraph.integration.dto.IntegrationResponse;
import com.synapsegraph.integration.dto.SlackConnectRequest;
import com.synapsegraph.integration.repository.IntegrationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class SlackIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(SlackIntegrationService.class);

    private final IntegrationRepository integrationRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public SlackIntegrationService(IntegrationRepository integrationRepository,
                                   ObjectMapper objectMapper) {
        this.integrationRepository = integrationRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().build();
    }

    public IntegrationResponse connect(UUID userId, SlackConnectRequest request) {
        log.info("Connecting Slack integration for user {}", userId);

        String metadata = toJson(Map.of("webhookUrl", request.webhookUrl()));

        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.SLACK)
                .orElseGet(() -> Integration.builder()
                        .userId(userId)
                        .provider(IntegrationProvider.SLACK)
                        .build());

        integration.setMetadata(metadata);
        integration.setConnected(true);

        try {
            if (!request.webhookUrl().contains("DUMMY") && !request.webhookUrl().contains("dummy") && !request.webhookUrl().contains("localhost")) {
                restClient.post()
                        .uri(request.webhookUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("text", "SynapseGraph connected successfully!"))
                        .retrieve()
                        .toBodilessEntity();
            } else {
                log.info("[DUMMY SLACK] Skipping test message for dummy webhook URL");
            }
        } catch (Exception e) {
            log.warn("Slack test message failed for user {}: {} — saving integration anyway", userId, e.getMessage());
        }

        integration = integrationRepository.save(integration);
        log.info("Slack integration connected for user {}", userId);

        return toResponse(integration);
    }

    public void sendNotification(UUID userId, String title, String message) {
        sendRichNotification(userId, title, message, null, null, null);
    }

    public void sendAssignmentNotification(UUID userId, String title, String message,
                                            UUID taskId, UUID assignmentId, String developerName) {
        sendRichNotification(userId, title, message, taskId, assignmentId, developerName);
    }

    private void sendRichNotification(UUID userId, String title, String message,
                                      UUID taskId, UUID assignmentId, String developerName) {
        try {
            Integration integration = integrationRepository
                    .findByUserIdAndProvider(userId, IntegrationProvider.SLACK)
                    .orElse(null);

            if (integration == null || !integration.isConnected()) {
                log.debug("Slack integration not found or not connected for user {}", userId);
                return;
            }

            SlackMetadata meta = fromJson(integration.getMetadata(), SlackMetadata.class);

            if (meta.webhookUrl() == null || meta.webhookUrl().isBlank()) {
                log.warn("Slack webhook URL not found in metadata for user {}", userId);
                return;
            }

            if (meta.webhookUrl().contains("DUMMY") || meta.webhookUrl().contains("dummy") || meta.webhookUrl().contains("localhost")) {
                log.info("[DUMMY SLACK] Notification for user {}: {} — {}", userId, title, message);
                if (taskId != null && assignmentId != null) {
                    log.info("[DUMMY SLACK] Buttons: [Accept] (action=accept:{}:{}) | [Decline] (action=decline:{}:{})",
                            taskId, assignmentId, taskId, assignmentId);
                }
                return;
            }

            java.util.List<Map<String, Object>> blocks = new java.util.ArrayList<>();
            blocks.add(Map.of("type", "header",
                    "text", Map.of("type", "plain_text", "text", title)));
            blocks.add(Map.of("type", "section",
                    "text", Map.of("type", "mrkdwn", "text", message)));

            if (taskId != null && assignmentId != null) {
                blocks.add(Map.of(
                        "type", "actions",
                        "elements", java.util.List.of(
                                Map.of(
                                        "type", "button",
                                        "text", Map.of("type", "plain_text", "text", "Accept", "emoji", true),
                                        "style", "primary",
                                        "value", "accept:" + taskId + ":" + assignmentId,
                                        "action_id", "sg_accept_" + assignmentId
                                ),
                                Map.of(
                                        "type", "button",
                                        "text", Map.of("type", "plain_text", "text", "Decline", "emoji", true),
                                        "style", "danger",
                                        "value", "decline:" + taskId + ":" + assignmentId,
                                        "action_id", "sg_decline_" + assignmentId
                                )
                        )
                ));
            }

            blocks.add(Map.of("type", "context",
                    "elements", java.util.List.of(
                            Map.of("type", "mrkdwn",
                                    "text", ":robot_face: Sent from *SynapseGraph*" +
                                            (developerName != null ? " | Developer: *" + developerName + "*" : ""))
                    )));

            Map<String, Object> payload = Map.of("blocks", blocks);

            restClient.post()
                    .uri(meta.webhookUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            log.info("Slack notification sent to user {}", userId);
        } catch (Exception e) {
            log.error("Failed to send Slack notification to user {}: {}", userId, e.getMessage());
        }
    }

    public void disconnect(UUID userId) {
        Integration integration = integrationRepository
                .findByUserIdAndProvider(userId, IntegrationProvider.SLACK)
                .orElseThrow(() -> new EntityNotFoundException("Slack integration", userId));
        integration.setConnected(false);
        integrationRepository.save(integration);
        log.info("Slack integration disconnected for user {}", userId);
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

    private <T> T fromJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to deserialize JSON", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SlackMetadata(String webhookUrl) {
    }
}
