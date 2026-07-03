package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ScoringEngine {

    private static final Logger log = LoggerFactory.getLogger(ScoringEngine.class);

    static final String DIM_SKILL_MATCH = "skillMatch";
    static final String DIM_EXPERIENCE = "experienceRelevance";
    static final String DIM_INTEREST = "interestAlignment";
    static final String DIM_BANDWIDTH = "bandwidthAvailability";
    static final String DIM_CAREER_GOAL = "careerGoalAlignment";
    static final String DIM_HISTORICAL = "historicalPerformance";

    private static final double WEIGHT_SKILL_MATCH = 0.40;
    private static final double WEIGHT_EXPERIENCE = 0.20;
    private static final double WEIGHT_INTEREST = 0.15;
    private static final double WEIGHT_BANDWIDTH = 0.10;
    private static final double WEIGHT_CAREER_GOAL = 0.10;
    private static final double WEIGHT_HISTORICAL = 0.05;

    private static final double COMPLETENESS_THRESHOLD_HIGH = 70.0;
    private static final double COMPLETENESS_THRESHOLD_MEDIUM = 40.0;
    private static final double SKILL_MATCH_THRESHOLD_HIGH = 70.0;
    private static final double SKILL_MATCH_THRESHOLD_MEDIUM = 50.0;
    private static final int TOTAL_COMPLETENESS_FIELDS = 9;

    private static final Map<String, Double> DEFAULT_WEIGHTS = Map.of(
            DIM_SKILL_MATCH, WEIGHT_SKILL_MATCH,
            DIM_EXPERIENCE, WEIGHT_EXPERIENCE,
            DIM_INTEREST, WEIGHT_INTEREST,
            DIM_BANDWIDTH, WEIGHT_BANDWIDTH,
            DIM_CAREER_GOAL, WEIGHT_CAREER_GOAL,
            DIM_HISTORICAL, WEIGHT_HISTORICAL
    );

    private final List<DimensionScorer> scorers;
    private final GBDTScoringEngine gbdtScoringEngine;

    public ScoringEngine(List<DimensionScorer> scorers, GBDTScoringEngine gbdtScoringEngine) {
        this.scorers = scorers;
        this.gbdtScoringEngine = gbdtScoringEngine;
    }

    public List<ScoringResult> scoreCandidates(
            List<DeveloperProfileDto> candidates,
            TaskDetailsDto taskDetails
    ) {
        return scoreCandidates(candidates, taskDetails, DEFAULT_WEIGHTS);
    }

    public List<ScoringResult> scoreCandidates(
            List<DeveloperProfileDto> candidates,
            TaskDetailsDto taskDetails,
            Map<String, Double> customWeights
    ) {
        Map<String, Double> weights = customWeights != null ? customWeights : DEFAULT_WEIGHTS;

        if (gbdtScoringEngine.isModelLoaded()) {
            log.info("Using GBDT (ML) scoring for {} candidates", candidates.size());
            List<ScoringResult> mlResults = gbdtScoringEngine.scoreCandidates(candidates, taskDetails, weights);
            if (!mlResults.isEmpty()) {
                return mlResults;
            }
            log.warn("GBDT scoring returned empty — falling back to rule-based scoring");
        }

        log.info("Using rule-based scoring for {} candidates for task '{}'", candidates.size(), taskDetails.title());

        List<ScoringResult> results = candidates.stream()
                .map(candidate -> scoreSingleCandidate(candidate, taskDetails, weights))
                .sorted(Comparator.comparingDouble(ScoringResult::compositeScore).reversed())
                .collect(Collectors.toList());

        log.info("Rule-based scoring complete. Top candidate score: {}",
                results.isEmpty() ? "N/A" : String.format("%.2f", results.get(0).compositeScore()));

        return results;
    }

    private ScoringResult scoreSingleCandidate(
            DeveloperProfileDto candidate,
            TaskDetailsDto taskDetails,
            Map<String, Double> weights
    ) {
        ScoringContext context = ScoringContext.of(candidate, taskDetails, weights);

        Map<String, Double> dimensionScores = new HashMap<>();
        double compositeScore = 0.0;

        for (DimensionScorer scorer : scorers) {
            String dimensionName = scorer.getDimensionName();
            double score = scorer.score(context);
            double weight = weights.getOrDefault(dimensionName, 0.0);

            dimensionScores.put(dimensionName, score);
            compositeScore += score * weight;
        }

        compositeScore = Math.round(compositeScore * 100.0) / 100.0;
        double profileCompleteness = computeProfileCompleteness(candidate);
        ConfidenceLevel confidence = determineConfidence(
                dimensionScores.getOrDefault(DIM_SKILL_MATCH, 0.0),
                profileCompleteness,
                candidate.assignmentCount()
        );

        log.debug("Candidate {} scored {}: confidence={}",
                candidate.developerId(), compositeScore, confidence);

        return new ScoringResult(
                candidate.developerId(),
                candidate.name(),
                candidate.title(),
                compositeScore,
                confidence,
                Map.copyOf(dimensionScores),
                profileCompleteness
        );
    }

    private ConfidenceLevel determineConfidence(
            double skillMatchScore,
            double profileCompleteness,
            int assignmentCount
    ) {
        boolean hasHistoricalData = assignmentCount > 0;

        if (profileCompleteness > COMPLETENESS_THRESHOLD_HIGH
                && skillMatchScore > SKILL_MATCH_THRESHOLD_HIGH
                && hasHistoricalData) {
            return ConfidenceLevel.HIGH;
        }

        if (profileCompleteness > COMPLETENESS_THRESHOLD_MEDIUM
                || skillMatchScore > SKILL_MATCH_THRESHOLD_MEDIUM) {
            return ConfidenceLevel.MEDIUM;
        }

        return ConfidenceLevel.LOW;
    }

    private double computeProfileCompleteness(DeveloperProfileDto profile) {
        int present = 0;

        if (isPresent(profile.name())) present++;
        if (isPresent(profile.title())) present++;
        if (isPresent(profile.skills())) present++;
        if (isPresent(profile.interests())) present++;
        if (isPresent(profile.projects())) present++;
        if (isPresent(profile.careerGoals())) present++;
        if (isPresent(profile.availabilityWindows())) present++;
        if (profile.avgRating() != null) present++;
        if (profile.assignmentCount() > 0) present++;

        return (double) present / TOTAL_COMPLETENESS_FIELDS * 100.0;
    }

    private boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }

    private boolean isPresent(List<?> list) {
        return list != null && !list.isEmpty();
    }
}
