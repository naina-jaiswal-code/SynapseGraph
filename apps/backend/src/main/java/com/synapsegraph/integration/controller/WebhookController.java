package com.synapsegraph.integration.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.integration.service.GithubIntegrationService;
import com.synapsegraph.matching.domain.Assignment;
import com.synapsegraph.matching.domain.AssignmentStatus;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.repository.AssignmentRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.matching.service.AssignmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final AssignmentService assignmentService;
    private final AssignmentRepository assignmentRepository;
    private final TaskRepository taskRepository;

    public WebhookController(AssignmentService assignmentService,
                             AssignmentRepository assignmentRepository,
                             TaskRepository taskRepository) {
        this.assignmentService = assignmentService;
        this.assignmentRepository = assignmentRepository;
        this.taskRepository = taskRepository;
    }

    @PostMapping("/slack/interactive")
    public ResponseEntity<Map<String, Object>> handleSlackInteractive(
            @RequestBody Map<String, Object> payload
    ) {
        try {
            String type = (String) payload.get("type");

            if ("interactive".equals(type)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> actions = (Map<String, Object>)
                        ((java.util.List<?>) payload.get("actions")).get(0);
                String actionValue = (String) actions.get("value");

                if (actionValue == null || !actionValue.contains(":")) {
                    return ResponseEntity.ok(Map.of("text", "Invalid action"));
                }

                String[] parts = actionValue.split(":");
                String action = parts[0];
                UUID taskId = UUID.fromString(parts[1]);
                UUID assignmentId = UUID.fromString(parts[2]);

                log.info("Slack interactive: action={}, taskId={}, assignmentId={}", action, taskId, assignmentId);

                Assignment assignment = assignmentRepository.findById(assignmentId)
                        .orElse(null);

                if (assignment == null) {
                    return ResponseEntity.ok(Map.of("text", "Assignment not found"));
                }

                if (assignment.getStatus() != AssignmentStatus.PENDING) {
                    return ResponseEntity.ok(Map.of("text", "Assignment already processed: " + assignment.getStatus()));
                }

                UUID developerId = assignment.getDeveloperId();

                switch (action) {
                    case "accept" -> {
                        assignmentService.acceptAssignment(assignmentId, developerId, null);
                        log.info("Assignment {} accepted via Slack button", assignmentId);
                        return ResponseEntity.ok(Map.of(
                                "text", ":white_check_mark: Assignment accepted! You can track progress in SynapseGraph."
                        ));
                    }
                    case "decline" -> {
                        assignmentService.declineAssignment(assignmentId, developerId, "Declined via Slack");
                        log.info("Assignment {} declined via Slack button", assignmentId);
                        return ResponseEntity.ok(Map.of(
                                "text", ":x: Assignment declined. The manager will be notified."
                        ));
                    }
                    default -> {
                        return ResponseEntity.ok(Map.of("text", "Unknown action: " + action));
                    }
                }
            }

            return ResponseEntity.ok(Map.of("text", "OK"));
        } catch (Exception e) {
            log.error("Error handling Slack interactive payload: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of("text", "Error processing request"));
        }
    }

    @PostMapping("/github")
    public ResponseEntity<ApiResponse<String>> handleGithubWebhook(
            @RequestHeader(value = "X-GitHub-Event", defaultValue = "") String eventType,
            @RequestBody JsonNode payload
    ) {
        log.info("GitHub webhook received: event={}", eventType);

        try {
            switch (eventType) {
                case "pull_request" -> handlePullRequest(payload);
                case "issues" -> handleIssueEvent(payload);
                default -> log.debug("Unhandled GitHub event: {}", eventType);
            }

            return ResponseEntity.ok(ApiResponse.success("Webhook processed"));
        } catch (Exception e) {
            log.error("Error processing GitHub webhook: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.success("Webhook received with errors"));
        }
    }

    private void handlePullRequest(JsonNode payload) {
        String action = payload.path("action").asText("");
        JsonNode pr = payload.path("pull_request");
        JsonNode repo = payload.path("repository");

        if (pr.isMissingNode() || repo.isMissingNode()) return;

        String prBody = pr.path("body").asText("");
        String prUrl = pr.path("html_url").asText("");
        String prTitle = pr.path("title").asText("");
        String repoFullName = repo.path("full_name").asText("");

        String taskRef = extractTaskRef(prBody, prTitle);
        if (taskRef == null) return;

        log.info("PR references task: {} (action={}, repo={})", taskRef, action, repoFullName);

        Task task = findTaskByExternalRef(taskRef, repoFullName);
        if (task == null) {
            log.debug("No task found with externalRef={}", taskRef);
            return;
        }

        java.util.List<Assignment> assignments = assignmentRepository.findByTaskId(task.getId());
        for (Assignment a : assignments) {
            if (a.getStatus() == AssignmentStatus.ACCEPTED || a.getStatus() == AssignmentStatus.PENDING) {
                switch (action) {
                    case "opened", "reopened", "ready_for_review" -> {
                        if (a.getStatus() == AssignmentStatus.ACCEPTED) {
                            a.setStatus(AssignmentStatus.IN_PROGRESS);
                            assignmentRepository.save(a);
                            log.info("Assignment {} moved to IN_PROGRESS (PR opened for task {})",
                                    a.getId(), task.getId());
                        }
                    }
                    case "closed" -> {
                        if (pr.path("merged").asBoolean(false)) {
                            log.info("PR merged for task {} — assignment {} ready for completion",
                                    task.getId(), a.getId());
                        }
                    }
                }
                break;
            }
        }
    }

    private void handleIssueEvent(JsonNode payload) {
        String action = payload.path("action").asText("");
        JsonNode issue = payload.path("issue");
        JsonNode repo = payload.path("repository");

        if (issue.isMissingNode() || repo.isMissingNode()) return;

        if ("closed".equals(action)) {
            String repoFullName = repo.path("full_name").asText("");
            String issueRef = repoFullName.split("/").length > 1
                    ? repoFullName.split("/")[1] + "#" + issue.path("number").asInt()
                    : "#" + issue.path("number").asInt();

            Task task = findTaskByExternalRef(issueRef, repoFullName);
            if (task != null) {
                log.info("GitHub issue {} closed — task {} may be complete", issueRef, task.getId());
            }
        }
    }

    private String extractTaskRef(String body, String title) {
        String combined = (body != null ? body : "") + " " + (title != null ? title : "");

        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "(?:fixes|closes|resolves|refs|references)\\s+([A-Za-z0-9_.-]+#[0-9]+)",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = pattern.matcher(combined);
        if (matcher.find()) {
            return matcher.group(1);
        }

        java.util.regex.Pattern sgPattern = java.util.regex.Pattern.compile(
                "SG-([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher sgMatcher = sgPattern.matcher(combined);
        if (sgMatcher.find()) {
            return sgMatcher.group(1);
        }

        return null;
    }

    private Task findTaskByExternalRef(String ref, String repoFullName) {
        if (ref == null) return null;

        if (ref.matches("^[0-9a-f]{8}-[0-9a-f]{4}-.*")) {
            try {
                return taskRepository.findById(UUID.fromString(ref)).orElse(null);
            } catch (Exception e) {
                return null;
            }
        }

        String repoShortName = repoFullName != null && repoFullName.contains("/")
                ? repoFullName.split("/")[1]
                : repoFullName;
        String normalizedRef = ref.contains("#") ? ref : repoShortName + "#" + ref;

        return taskRepository.findByExternalRef(normalizedRef).orElse(null);
    }
}
