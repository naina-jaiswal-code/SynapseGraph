package com.synapsegraph.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record RecommendationRequest(
        @NotBlank String jobId,
        @NotBlank String taskId,
        @NotNull TaskDetails taskDetails,
        Options options
) {

    public record TaskDetails(
            String title,
            String description,
            List<RequiredSkill> requiredSkills,
            String complexity,
            LocalDate startDate,
            LocalDate deadline
    ) {}

    public record RequiredSkill(
            String skill,
            ProficiencyLevel minProficiency
    ) {}

    public record Options(
            Integer topN,
            Boolean includeExplanations,
            Double minScore
    ) {

        public static final int DEFAULT_TOP_N = 10;
        public static final boolean DEFAULT_INCLUDE_EXPLANATIONS = true;
        public static final double DEFAULT_MIN_SCORE = 0.0;

        public int topNOrDefault() {
            return topN != null ? topN : DEFAULT_TOP_N;
        }

        public boolean includeExplanationsOrDefault() {
            return includeExplanations != null ? includeExplanations : DEFAULT_INCLUDE_EXPLANATIONS;
        }

        public double minScoreOrDefault() {
            return minScore != null ? minScore : DEFAULT_MIN_SCORE;
        }
    }
}
