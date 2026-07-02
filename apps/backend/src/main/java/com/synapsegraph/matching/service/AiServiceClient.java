package com.synapsegraph.matching.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.synapsegraph.matching.dto.TaskRequirementResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
public class AiServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AiServiceClient.class);

    private final RestClient restClient;
    private final Executor taskExecutor;

    public AiServiceClient(@Value("${ai.service.url:http://localhost:8000}") String aiServiceUrl,
                           @Qualifier("taskExecutor") Executor taskExecutor) {
        this.restClient = RestClient.builder().baseUrl(aiServiceUrl).build();
        this.taskExecutor = taskExecutor;
    }

    public CompletableFuture<AiRecommendationResponse> requestRecommendations(
            UUID taskId, String taskTitle, String taskDescription,
            List<TaskRequirementResponse> requirements, String complexity,
            LocalDate startDate, LocalDate deadline) {

        List<AiRecommendationRequest.RequiredSkill> requiredSkills = requirements == null
                ? List.of()
                : requirements.stream()
                        .map(r -> new AiRecommendationRequest.RequiredSkill(
                                r.skillId(), r.skillName(), r.minProficiency(), r.weight()))
                        .toList();

        AiRecommendationRequest requestBody = new AiRecommendationRequest(
                UUID.randomUUID(),
                taskId,
                new AiRecommendationRequest.TaskDetails(
                        taskTitle, taskDescription, requiredSkills, complexity, startDate, deadline),
                new AiRecommendationRequest.Options(10, true, 30));

        return CompletableFuture.supplyAsync(() -> {
            log.info("Requesting recommendations from AI service for task {}", taskId);
            return restClient.post()
                    .uri("/api/v1/ai/recommendations")
                    .body(requestBody)
                    .retrieve()
                    .body(AiRecommendationResponse.class);
        }, taskExecutor);
    }

    public boolean isAvailable() {
        try {
            HealthResponse health = restClient.get()
                    .uri("/actuator/health")
                    .retrieve()
                    .body(HealthResponse.class);
            return health != null && "UP".equalsIgnoreCase(health.status());
        } catch (Exception e) {
            log.warn("AI service health check failed: {}", e.getMessage());
            return false;
        }
    }

    public record AiRecommendationRequest(UUID jobId, UUID taskId, TaskDetails taskDetails, Options options) {
        public record TaskDetails(String title, String description, List<RequiredSkill> requiredSkills,
                                  String complexity, LocalDate startDate, LocalDate deadline) {
        }

        public record RequiredSkill(UUID skillId, String skillName, String minProficiency, double weight) {
        }

        public record Options(int topN, boolean includeExplanations, int minScore) {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AiRecommendationResponse(UUID jobId, UUID taskId, String status,
                                           List<RecommendationItem> recommendations, Metadata metadata) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record RecommendationItem(int rank, UUID developerId, String developerName,
                                         double compositeScore, String confidence,
                                         List<DimensionScore> dimensionScores,
                                         String explanation, String potentialConcerns) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record DimensionScore(String dimension, double score, double weight) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Metadata(int count) {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record HealthResponse(String status) {
    }
}
