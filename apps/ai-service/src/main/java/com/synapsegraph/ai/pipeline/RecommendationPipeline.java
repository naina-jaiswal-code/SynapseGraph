package com.synapsegraph.ai.pipeline;

import com.synapsegraph.ai.client.LlmClientFactory;
import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.ProficiencyLevel;
import com.synapsegraph.ai.dto.RecommendationRequest;
import com.synapsegraph.ai.dto.RecommendationResponse;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import com.synapsegraph.ai.explanation.ExplanationContext;
import com.synapsegraph.ai.explanation.ExplanationGenerator;
import com.synapsegraph.ai.explanation.ExplanationResult;
import com.synapsegraph.ai.scoring.ScoringResult;
import com.synapsegraph.ai.scoring.ScoringEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class RecommendationPipeline {

    private static final Logger log = LoggerFactory.getLogger(RecommendationPipeline.class);
    private static final double DEFAULT_SKILL_WEIGHT = 1.0;

    private final CandidateFetcher candidateFetcher;
    private final ScoringEngine scoringEngine;
    private final ExplanationGenerator explanationGenerator;
    private final LlmClientFactory llmClientFactory;

    private final Map<String, RecommendationResponse> jobStore = new ConcurrentHashMap<>();

    public RecommendationPipeline(
            CandidateFetcher candidateFetcher,
            ScoringEngine scoringEngine,
            ExplanationGenerator explanationGenerator,
            LlmClientFactory llmClientFactory
    ) {
        this.candidateFetcher = candidateFetcher;
        this.scoringEngine = scoringEngine;
        this.explanationGenerator = explanationGenerator;
        this.llmClientFactory = llmClientFactory;
    }

    public void submitJob(RecommendationRequest request) {
        log.info("Submitting recommendation job '{}' for task '{}'", request.jobId(), request.taskId());

        jobStore.put(request.jobId(), createPendingResponse(request));

        CompletableFuture.runAsync(() -> {
            try {
                RecommendationResponse response = process(request);
                jobStore.put(request.jobId(), response);
                log.info("Recommendation job '{}' completed successfully", request.jobId());
            } catch (Exception e) {
                log.error("Recommendation job '{}' failed: {}", request.jobId(), e.getMessage(), e);
                jobStore.put(request.jobId(), createFailedResponse(request, e));
            }
        });
    }

    public RecommendationResponse getJobResult(String jobId) {
        return jobStore.get(jobId);
    }

    public RecommendationResponse process(RecommendationRequest request) {
        long startTime = System.currentTimeMillis();

        jobStore.put(request.jobId(), createProcessingResponse(request));

        List<DeveloperProfileDto> candidates = candidateFetcher.fetchCandidates(request);
        log.info("Fetched {} candidates for job '{}'", candidates.size(), request.jobId());

        if (candidates.isEmpty()) {
            return buildEmptyResponse(request, startTime);
        }

        TaskDetailsDto taskDetails = toTaskDetailsDto(request);
        List<ScoringResult> scoredResults = scoringEngine.scoreCandidates(candidates, taskDetails);

        RecommendationRequest.Options options = request.options();
        int topN = options != null ? options.topNOrDefault() : RecommendationRequest.Options.DEFAULT_TOP_N;
        boolean includeExplanations = options != null
                ? options.includeExplanationsOrDefault()
                : RecommendationRequest.Options.DEFAULT_INCLUDE_EXPLANATIONS;
        double minScore = options != null
                ? options.minScoreOrDefault()
                : RecommendationRequest.Options.DEFAULT_MIN_SCORE;

        List<ScoringResult> filtered = scoredResults.stream()
                .filter(result -> result.compositeScore() >= minScore)
                .toList();

        List<ScoringResult> topResults = filtered.stream()
                .limit(topN)
                .toList();

        List<RecommendationResponse.RecommendationItem> items = new ArrayList<>();
        AtomicInteger rank = new AtomicInteger(1);

        for (ScoringResult result : topResults) {
            String explanation = null;
            String potentialConcerns = null;

            if (includeExplanations) {
                DeveloperProfileDto profile = findProfile(candidates, result.developerId());
                ExplanationContext explanationContext = buildExplanationContext(profile, result, taskDetails);
                ExplanationResult explanationResult = explanationGenerator.generate(explanationContext);
                explanation = explanationResult.explanation();
                potentialConcerns = explanationResult.potentialConcerns();
            }

            items.add(new RecommendationResponse.RecommendationItem(
                    rank.getAndIncrement(),
                    result.developerId(),
                    result.developerName(),
                    result.developerTitle(),
                    result.compositeScore(),
                    result.confidence(),
                    result.dimensionScores(),
                    explanation,
                    potentialConcerns
            ));
        }

        long processingTimeMs = System.currentTimeMillis() - startTime;

        return new RecommendationResponse(
                request.jobId(),
                request.taskId(),
                RecommendationResponse.STATUS_COMPLETED,
                items,
                new RecommendationResponse.Metadata(
                        candidates.size(),
                        Instant.now(),
                        llmClientFactory.getConfiguredProviderName(),
                        processingTimeMs
                )
        );
    }

    private TaskDetailsDto toTaskDetailsDto(RecommendationRequest request) {
        RecommendationRequest.TaskDetails taskDetails = request.taskDetails();
        if (taskDetails == null) {
            return new TaskDetailsDto(
                    request.taskId(), "", "", "", List.of(), "", null, null);
        }

        List<TaskDetailsDto.SkillRequirement> requiredSkills = taskDetails.requiredSkills() != null
                ? taskDetails.requiredSkills().stream()
                        .map(req -> new TaskDetailsDto.SkillRequirement(
                                req.skill(),
                                req.skill(),
                                req.minProficiency(),
                                DEFAULT_SKILL_WEIGHT))
                        .collect(Collectors.toList())
                : Collections.emptyList();

        return new TaskDetailsDto(
                request.taskId(),
                taskDetails.title(),
                taskDetails.description(),
                "",
                requiredSkills,
                taskDetails.complexity(),
                taskDetails.startDate(),
                taskDetails.deadline()
        );
    }

    private ExplanationContext buildExplanationContext(
            DeveloperProfileDto profile,
            ScoringResult result,
            TaskDetailsDto taskDetails
    ) {
        if (profile == null) {
            return ExplanationContext.of(
                    "Unknown", "Unknown",
                    taskDetails.title(), taskDetails.description(),
                    result.dimensionScores(),
                    List.of(), List.of(), 0.0);
        }

        List<String> recentProjects = profile.projects() != null
                ? profile.projects().stream()
                        .map(DeveloperProfileDto.Project::name)
                        .collect(Collectors.toList())
                : List.of();

        return ExplanationContext.of(
                profile.name(),
                profile.title(),
                taskDetails.title(),
                taskDetails.description(),
                result.dimensionScores(),
                recentProjects,
                profile.careerGoals() != null ? profile.careerGoals() : List.of(),
                profile.bandwidthPct()
        );
    }

    private DeveloperProfileDto findProfile(List<DeveloperProfileDto> candidates, String developerId) {
        return candidates.stream()
                .filter(c -> c.developerId() != null && c.developerId().equals(developerId))
                .findFirst()
                .orElse(null);
    }

    private RecommendationResponse buildEmptyResponse(RecommendationRequest request, long startTime) {
        long processingTimeMs = System.currentTimeMillis() - startTime;
        return new RecommendationResponse(
                request.jobId(),
                request.taskId(),
                RecommendationResponse.STATUS_COMPLETED,
                List.of(),
                new RecommendationResponse.Metadata(
                        0,
                        Instant.now(),
                        llmClientFactory.getConfiguredProviderName(),
                        processingTimeMs
                )
        );
    }

    private RecommendationResponse createPendingResponse(RecommendationRequest request) {
        return new RecommendationResponse(
                request.jobId(),
                request.taskId(),
                RecommendationResponse.STATUS_PENDING,
                List.of(),
                new RecommendationResponse.Metadata(
                        0, Instant.now(), llmClientFactory.getConfiguredProviderName(), 0)
        );
    }

    private RecommendationResponse createProcessingResponse(RecommendationRequest request) {
        return new RecommendationResponse(
                request.jobId(),
                request.taskId(),
                RecommendationResponse.STATUS_PROCESSING,
                List.of(),
                new RecommendationResponse.Metadata(
                        0, Instant.now(), llmClientFactory.getConfiguredProviderName(), 0)
        );
    }

    private RecommendationResponse createFailedResponse(RecommendationRequest request, Exception e) {
        return new RecommendationResponse(
                request.jobId(),
                request.taskId(),
                RecommendationResponse.STATUS_FAILED,
                List.of(),
                new RecommendationResponse.Metadata(
                        0, Instant.now(), llmClientFactory.getConfiguredProviderName(), 0)
        );
    }
}
