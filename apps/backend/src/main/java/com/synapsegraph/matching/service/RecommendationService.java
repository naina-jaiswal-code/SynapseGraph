package com.synapsegraph.matching.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.domain.RoleName;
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
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.ProficiencyLevel;
import com.synapsegraph.profile.repository.ProfileRepository;
import com.synapsegraph.profile.repository.BandwidthRepository;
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
    private final BandwidthRepository bandwidthRepository;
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
                                 BandwidthRepository bandwidthRepository,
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
        this.bandwidthRepository = bandwidthRepository;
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
                log.warn("AI service unavailable for task {}, generating local recommendations", taskId);
                try {
                    self.generateAndPersistLocalRecommendations(taskId);
                } catch (Exception e) {
                    log.error("Local recommendation generation also failed for task {}", taskId, e);
                }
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

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generateAndPersistLocalRecommendations(UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task", taskId));
        AiServiceClient.AiRecommendationResponse localResponse = generateLocalRecommendations(task);
        persistRecommendations(taskId, localResponse);
    }

    private AiServiceClient.AiRecommendationResponse generateLocalRecommendations(Task task) {
        log.info("Generating local recommendations for task '{}'", task.getTitle());

        List<User> developers = userRepository.findAll().stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.DEVELOPER))
                .toList();

        List<AiServiceClient.AiRecommendationResponse.RecommendationItem> items = new java.util.ArrayList<>();

        Set<String> requiredSkillNames = task.getRequirements() == null ? Set.of()
                : task.getRequirements().stream()
                        .map(tr -> tr.getSkill().getName().toLowerCase())
                        .collect(Collectors.toSet());

        for (User dev : developers) {
            Profile profile = profileRepository.findByUserId(dev.getId()).orElse(null);
            if (profile == null) continue;

            Map<String, Double> dimScores = new HashMap<>();
            double skillMatch = scoreSkillMatch(profile, task);
            double experience = scoreExperience(profile, task);
            double interest = 50.0;
            double bandwidth = scoreBandwidth(profile);
            double careerGoal = scoreCareerGoal(profile, task);
            double historical = 50.0;

            dimScores.put("skillMatch", skillMatch);
            dimScores.put("experienceRelevance", experience);
            dimScores.put("interestAlignment", interest);
            dimScores.put("bandwidthAvailability", bandwidth);
            dimScores.put("careerGoalAlignment", careerGoal);
            dimScores.put("historicalPerformance", historical);

            double composite = skillMatch * 0.40 + experience * 0.20 + interest * 0.15
                    + bandwidth * 0.10 + careerGoal * 0.10 + historical * 0.05;
            composite = Math.round(composite * 100.0) / 100.0;

            if (composite < 30) continue;

            String confidence = composite > 70 && skillMatch > 70 ? "HIGH"
                    : composite > 50 || skillMatch > 50 ? "MEDIUM" : "LOW";

            String explanation = buildExplanation(dev, profile, skillMatch, bandwidth, careerGoal, requiredSkillNames);
            String concerns = buildConcerns(skillMatch, bandwidth, requiredSkillNames, profile);

            List<AiServiceClient.AiRecommendationResponse.DimensionScore> dsList = dimScores.entrySet().stream()
                    .map(e -> new AiServiceClient.AiRecommendationResponse.DimensionScore(
                            e.getKey(), e.getValue(), getWeightForDimension(e.getKey())))
                    .toList();

            items.add(new AiServiceClient.AiRecommendationResponse.RecommendationItem(
                    0, dev.getId(), dev.getFirstName() + " " + dev.getLastName(),
                    composite, confidence, dsList, explanation, concerns));
        }

        items.sort((a, b) -> Double.compare(b.compositeScore(), a.compositeScore()));
        for (int i = 0; i < items.size(); i++) {
            AiServiceClient.AiRecommendationResponse.RecommendationItem item = items.get(i);
            items.set(i, new AiServiceClient.AiRecommendationResponse.RecommendationItem(
                    i + 1, item.developerId(), item.developerName(),
                    item.compositeScore(), item.confidence(), item.dimensionScores(),
                    item.explanation(), item.potentialConcerns()));
        }

        if (items.size() > 10) items = items.subList(0, 10);

        log.info("Generated {} local recommendations for task '{}'", items.size(), task.getTitle());

        return new AiServiceClient.AiRecommendationResponse(
                UUID.randomUUID(), task.getId(), "COMPLETED", items,
                new AiServiceClient.AiRecommendationResponse.Metadata(items.size()));
    }

    private double getWeightForDimension(String dimension) {
        return switch (dimension) {
            case "skillMatch" -> 0.40;
            case "experienceRelevance" -> 0.20;
            case "interestAlignment" -> 0.15;
            case "bandwidthAvailability" -> 0.10;
            case "careerGoalAlignment" -> 0.10;
            case "historicalPerformance" -> 0.05;
            default -> 0.0;
        };
    }

    private double scoreSkillMatch(Profile profile, Task task) {
        if (task.getRequirements() == null || task.getRequirements().isEmpty()) return 50.0;
        Map<String, Integer> devSkills = new HashMap<>();
        if (profile.getDeveloperSkills() != null) {
            for (DeveloperSkill ds : profile.getDeveloperSkills()) {
                int val = ds.getProficiency() != null ? ds.getProficiency().getNumericValue() : 0;
                devSkills.put(ds.getSkill().getName().toLowerCase(), val);
            }
        }
        List<Double> scores = new java.util.ArrayList<>();
        for (var req : task.getRequirements()) {
            String skillName = req.getSkill().getName().toLowerCase();
            int minProf = req.getMinProficiency() != null ? req.getMinProficiency().getNumericValue() : 0;
            int devProf = devSkills.getOrDefault(skillName, 0);
            if (devProf == 0) scores.add(0.0);
            else if (minProf == 0) scores.add((double) devProf);
            else if (devProf >= minProf) {
                int diff = devProf - minProf;
                double bonus = diff <= 25 ? 10 : 20;
                scores.add(Math.min(100, devProf + bonus));
            } else scores.add(devProf * 0.5);
        }
        return scores.stream().mapToDouble(d -> d).average().orElse(50.0);
    }

    private double scoreExperience(Profile profile, Task task) {
        if (profile.getProjects() == null || profile.getProjects().isEmpty()) return 0.0;
        Set<String> taskSkills = task.getRequirements() == null ? Set.of()
                : task.getRequirements().stream().map(tr -> tr.getSkill().getName().toLowerCase()).collect(Collectors.toSet());
        double best = 0.0;
        for (var proj : profile.getProjects()) {
            Set<String> techs = new java.util.HashSet<>();
            if (proj.getTechnologies() != null) {
                proj.getTechnologies().forEach(t -> techs.add(t.getName().toLowerCase()));
            }
            double techOverlap = taskSkills.isEmpty() ? 0 : (double) techs.stream().filter(taskSkills::contains).count() / taskSkills.size();
            best = Math.max(best, techOverlap * 100);
        }
        return best;
    }

    private double scoreBandwidth(Profile profile) {
        return bandwidthRepository.findByProfileId(profile.getId())
                .map(b -> {
                    double pct = b.getCurrentPct() != null ? b.getCurrentPct().doubleValue() : 100.0;
                    double available = 100.0 - pct;
                    if (available < 20) return available * 0.3;
                    if (available >= 80) return 100.0;
                    return available;
                })
                .orElse(100.0);
    }

    private double scoreCareerGoal(Profile profile, Task task) {
        if (profile.getCareerGoals() == null || profile.getCareerGoals().isEmpty()) return 50.0;
        Set<String> taskSkills = task.getRequirements() == null ? Set.of()
                : task.getRequirements().stream().map(tr -> tr.getSkill().getName().toLowerCase()).collect(Collectors.toSet());
        Set<String> taskTitleWords = task.getTitle() != null
                ? java.util.Arrays.stream(task.getTitle().split("\\s+")).filter(w -> w.length() >= 3).map(String::toLowerCase).collect(Collectors.toSet())
                : Set.of();
        double best = 0.0;
        for (var goal : profile.getCareerGoals()) {
            String targetRole = goal.getTargetRole() != null ? goal.getTargetRole().toLowerCase() : "";
            Set<String> goalKeywords = new java.util.HashSet<>(java.util.Arrays.asList(targetRole.split("\\s+")));
            if (goal.getDesiredSkills() != null) {
                goalKeywords.addAll(goal.getDesiredSkills().stream().map(String::toLowerCase).collect(Collectors.toSet()));
            }
            double base = 60.0;
            for (String ts : taskSkills) { if (goalKeywords.contains(ts)) { base += 20; break; } }
            for (String tw : taskTitleWords) { if (goalKeywords.contains(tw)) { base += 20; break; } }
            best = Math.max(best, Math.min(100.0, base));
        }
        return best;
    }

    private String buildExplanation(User dev, Profile profile, double skillMatch,
                                      double bandwidth, double careerGoal, Set<String> requiredSkills) {
        StringBuilder sb = new StringBuilder();
        sb.append(dev.getFirstName()).append(" ").append(dev.getLastName());
        sb.append(" is a ");
        if (skillMatch > 70) sb.append("strong");
        else if (skillMatch > 50) sb.append("moderate");
        else sb.append("partial");
        sb.append(" match for this task. ");

        Set<String> matchedSkills = new java.util.HashSet<>();
        Set<String> missingSkills = new java.util.HashSet<>();
        if (profile.getDeveloperSkills() != null) {
            Set<String> devSkillNames = profile.getDeveloperSkills().stream()
                    .map(s -> s.getSkill().getName().toLowerCase()).collect(Collectors.toSet());
            for (String req : requiredSkills) {
                if (devSkillNames.contains(req)) matchedSkills.add(req);
                else missingSkills.add(req);
            }
        }
        if (!matchedSkills.isEmpty()) sb.append("Key strengths: ").append(String.join(", ", matchedSkills)).append(". ");
        if (!missingSkills.isEmpty()) sb.append("Missing: ").append(String.join(", ", missingSkills)).append(". ");
        if (bandwidth > 70) sb.append("Has good bandwidth availability. ");
        else if (bandwidth < 30) sb.append("May have limited bandwidth. ");
        if (careerGoal > 70) sb.append("Aligns well with career goals. ");

        return sb.toString().trim();
    }

    private String buildConcerns(double skillMatch, double bandwidth, Set<String> requiredSkills, Profile profile) {
        List<String> concerns = new java.util.ArrayList<>();
        if (skillMatch < 50) concerns.add("Skill match is below 50%");
        if (bandwidth < 30) concerns.add("Limited bandwidth availability");
        if (!requiredSkills.isEmpty() && (profile.getDeveloperSkills() == null || profile.getDeveloperSkills().isEmpty())) {
            concerns.add("No skills listed on profile");
        }
        return concerns.isEmpty() ? null : String.join("; ", concerns);
    }
}
