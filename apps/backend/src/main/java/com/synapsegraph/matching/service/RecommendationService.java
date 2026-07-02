package com.synapsegraph.matching.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.matching.domain.ConfidenceLevel;
import com.synapsegraph.matching.domain.FeedbackType;
import com.synapsegraph.matching.domain.Recommendation;
import com.synapsegraph.matching.domain.RecommendationDimensionScore;
import com.synapsegraph.matching.domain.RecommendationFeedback;
import com.synapsegraph.matching.domain.RecommendationStatus;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.dto.RecommendationFeedbackRequest;
import com.synapsegraph.matching.dto.RecommendationResponse;
import com.synapsegraph.matching.dto.TaskRequirementResponse;
import com.synapsegraph.matching.repository.RecommendationDimensionScoreRepository;
import com.synapsegraph.matching.repository.RecommendationFeedbackRepository;
import com.synapsegraph.matching.repository.RecommendationRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.notification.domain.NotificationType;
import com.synapsegraph.notification.service.NotificationService;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@Transactional
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private final RecommendationRepository recommendationRepository;
    private final RecommendationDimensionScoreRepository dimensionScoreRepository;
    private final RecommendationFeedbackRepository feedbackRepository;
    private final TaskRepository taskRepository;
    private final AiServiceClient aiServiceClient;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ObjectMapper objectMapper;
    private final RecommendationService self;
    private final NotificationService notificationService;

    private final Map<UUID, Instant> lastGenerationTime = new ConcurrentHashMap<>();

    public RecommendationService(RecommendationRepository recommendationRepository,
                                 RecommendationDimensionScoreRepository dimensionScoreRepository,
                                 RecommendationFeedbackRepository feedbackRepository,
                                 TaskRepository taskRepository,
                                 AiServiceClient aiServiceClient,
                                 UserRepository userRepository,
                                 ProfileRepository profileRepository,
                                 ObjectMapper objectMapper,
                                 @Lazy RecommendationService self,
                                 @Lazy NotificationService notificationService) {
        this.recommendationRepository = recommendationRepository;
        this.dimensionScoreRepository = dimensionScoreRepository;
        this.feedbackRepository = feedbackRepository;
        this.taskRepository = taskRepository;
        this.aiServiceClient = aiServiceClient;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.objectMapper = objectMapper;
        this.self = self;
        this.notificationService = notificationService;
    }

    public void triggerRecommendations(UUID taskId) {
        lastGenerationTime.put(taskId, Instant.now());
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task", taskId));
        deleteRecommendationsForTask(taskId);

        List<TaskRequirementResponse> requirements = task.getRequirements() == null
                ? List.of()
                : task.getRequirements().stream()
                        .map(tr -> new TaskRequirementResponse(
                                tr.getId(),
                                tr.getSkill().getId(),
                                tr.getSkill().getName(),
                                tr.getMinProficiency() != null ? tr.getMinProficiency().name() : null,
                                tr.getWeight() != null ? tr.getWeight().doubleValue() : 0.0))
                        .toList();

        log.info("Triggering AI recommendations for task {}", taskId);
        CompletableFuture<AiServiceClient.AiRecommendationResponse> future =
                aiServiceClient.requestRecommendations(
                        taskId,
                        task.getTitle(),
                        task.getDescription(),
                        requirements,
                        task.getComplexity() != null ? task.getComplexity().name() : null,
                        task.getStartDate(),
                        task.getDeadline());

        future.whenComplete((response, ex) -> {
            if (ex != null) {
                log.error("AI recommendation request failed for task {}", taskId, ex);
            } else {
                try {
                    self.persistRecommendations(taskId, response);
                } catch (Exception e) {
                    log.error("Failed to persist AI recommendations for task {}", taskId, e);
                }
            }
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void persistRecommendations(UUID taskId, AiServiceClient.AiRecommendationResponse response) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task", taskId));

        List<AiServiceClient.AiRecommendationResponse.RecommendationItem> items =
                response == null ? null : response.recommendations();

        if (items == null || items.isEmpty()) {
            log.warn("AI service returned no recommendations for task {}", taskId);
            task.setStatus(TaskStatus.RECOMMENDATIONS_GENERATED);
            taskRepository.save(task);
            try {
                notificationService.createNotification(
                        task.getCreatedBy(),
                        NotificationType.RECOMMENDATION_READY,
                        "Recommendations ready",
                        "AI has generated 0 recommendations for '" + task.getTitle() + "'",
                        null);
            } catch (Exception e) {
                log.warn("Failed to send recommendation ready notification: {}", e.getMessage());
            }
            return;
        }

        Instant now = Instant.now();
        int saved = 0;
        for (AiServiceClient.AiRecommendationResponse.RecommendationItem item : items) {
            Recommendation recommendation = Recommendation.builder()
                    .task(task)
                    .developerId(item.developerId())
                    .rank(item.rank())
                    .compositeScore(BigDecimal.valueOf(item.compositeScore()))
                    .confidence(parseConfidence(item.confidence()))
                    .explanation(item.explanation())
                    .potentialConcerns(item.potentialConcerns())
                    .status(RecommendationStatus.GENERATED)
                    .generatedAt(now)
                    .snapshot(serializeSnapshot(item))
                    .build();
            recommendation = recommendationRepository.save(recommendation);

            if (item.dimensionScores() != null) {
                for (AiServiceClient.AiRecommendationResponse.DimensionScore ds : item.dimensionScores()) {
                    RecommendationDimensionScore score = RecommendationDimensionScore.builder()
                            .recommendation(recommendation)
                            .dimension(ds.dimension())
                            .score(BigDecimal.valueOf(ds.score()))
                            .weight(BigDecimal.valueOf(ds.weight()))
                            .build();
                    dimensionScoreRepository.save(score);
                }
            }
            saved++;
        }

        task.setStatus(TaskStatus.RECOMMENDATIONS_GENERATED);
        taskRepository.save(task);
        log.info("Persisted {} recommendations for task {}", saved, taskId);
        try {
            notificationService.createNotification(
                    task.getCreatedBy(),
                    NotificationType.RECOMMENDATION_READY,
                    "Recommendations ready",
                    "AI has generated " + saved + " recommendations for '" + task.getTitle() + "'",
                    null);
        } catch (Exception e) {
            log.warn("Failed to send recommendation ready notification: {}", e.getMessage());
        }
    }

    public List<RecommendationResponse> getRecommendations(UUID taskId) {
        List<Recommendation> recommendations = recommendationRepository.findByTaskIdOrderByRankAsc(taskId);
        if (recommendations.isEmpty()) {
            return List.of();
        }
        Set<UUID> developerIds = recommendations.stream()
                .map(Recommendation::getDeveloperId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, User> userMap = developerIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(developerIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u));

        Map<UUID, String> titleMap = new HashMap<>();
        for (UUID developerId : developerIds) {
            profileRepository.findByUserId(developerId)
                    .map(Profile::getTitle)
                    .ifPresent(title -> titleMap.put(developerId, title));
        }

        return recommendations.stream()
                .map(rec -> toResponse(rec, userMap, titleMap))
                .toList();
    }

    public void shortlistRecommendation(UUID recommendationId) {
        Recommendation recommendation = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new EntityNotFoundException("Recommendation", recommendationId));
        recommendation.setStatus(RecommendationStatus.SHORTLISTED);
        recommendationRepository.save(recommendation);
        log.info("Recommendation {} shortlisted", recommendationId);
    }

    public void submitFeedback(UUID recommendationId, UUID managerId, RecommendationFeedbackRequest request) {
        Recommendation recommendation = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new EntityNotFoundException("Recommendation", recommendationId));
        FeedbackType feedbackType = FeedbackType.valueOf(request.feedbackType());

        RecommendationFeedback feedback = RecommendationFeedback.builder()
                .recommendation(recommendation)
                .feedbackType(feedbackType)
                .reason(request.reason())
                .overrideDeveloperId(request.overrideDeveloperId())
                .createdBy(managerId)
                .build();
        feedbackRepository.save(feedback);

        switch (feedbackType) {
            case ACCEPTED -> recommendation.setStatus(RecommendationStatus.ACCEPTED);
            case REJECTED -> recommendation.setStatus(RecommendationStatus.REJECTED);
            case OVERRIDDEN -> recommendation.setStatus(RecommendationStatus.OVERRIDDEN);
        }
        recommendationRepository.save(recommendation);
        log.info("Feedback {} submitted for recommendation {} by manager {}",
                feedbackType, recommendationId, managerId);
    }

    public void regenerateRecommendations(UUID taskId) {
        Instant last = lastGenerationTime.get(taskId);
        if (last != null && last.isAfter(Instant.now().minus(Duration.ofMinutes(1)))) {
            throw new BusinessException(ErrorCode.RATE_LIMIT_EXCEEDED,
                    "Recommendations can only be regenerated once per minute");
        }
        log.info("Regenerating recommendations for task {}", taskId);
        triggerRecommendations(taskId);
    }

    private void deleteRecommendationsForTask(UUID taskId) {
        List<Recommendation> existing = recommendationRepository.findByTaskIdOrderByRankAsc(taskId);
        for (Recommendation recommendation : existing) {
            dimensionScoreRepository.deleteByRecommendationId(recommendation.getId());
        }
        if (!existing.isEmpty()) {
            recommendationRepository.deleteByTaskId(taskId);
            log.debug("Deleted {} existing recommendations for task {}", existing.size(), taskId);
        }
    }

    private RecommendationResponse toResponse(Recommendation recommendation,
                                              Map<UUID, User> userMap,
                                              Map<UUID, String> titleMap) {
        Map<String, Double> dimensionScores = dimensionScoreRepository
                .findByRecommendationId(recommendation.getId())
                .stream()
                .collect(Collectors.toMap(
                        RecommendationDimensionScore::getDimension,
                        ds -> ds.getScore() != null ? ds.getScore().doubleValue() : 0.0,
                        (a, b) -> a));

        String developerName = null;
        User developer = userMap.get(recommendation.getDeveloperId());
        if (developer != null) {
            developerName = (developer.getFirstName() + " " + developer.getLastName()).trim();
        }

        return new RecommendationResponse(
                recommendation.getId(),
                recommendation.getRank(),
                recommendation.getDeveloperId(),
                developerName,
                titleMap.get(recommendation.getDeveloperId()),
                recommendation.getCompositeScore() != null ? recommendation.getCompositeScore().doubleValue() : 0.0,
                recommendation.getConfidence() != null ? recommendation.getConfidence().name() : null,
                dimensionScores,
                recommendation.getExplanation(),
                recommendation.getPotentialConcerns(),
                recommendation.getStatus() != null ? recommendation.getStatus().name() : null,
                recommendation.getStatus() == RecommendationStatus.SHORTLISTED,
                recommendation.getGeneratedAt()
        );
    }

    private ConfidenceLevel parseConfidence(String confidence) {
        if (confidence == null || confidence.isBlank()) {
            return ConfidenceLevel.MEDIUM;
        }
        try {
            return ConfidenceLevel.valueOf(confidence.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ConfidenceLevel.MEDIUM;
        }
    }

    private String serializeSnapshot(AiServiceClient.AiRecommendationResponse.RecommendationItem item) {
        try {
            return objectMapper.writeValueAsString(item);
        } catch (Exception e) {
            log.warn("Failed to serialize recommendation snapshot: {}", e.getMessage());
            return null;
        }
    }
}
