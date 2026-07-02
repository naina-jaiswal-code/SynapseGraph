package com.synapsegraph.ai.dto;

import com.synapsegraph.ai.scoring.ConfidenceLevel;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RecommendationResponse(
        String jobId,
        String taskId,
        String status,
        List<RecommendationItem> recommendations,
        Metadata metadata
) {

    public record RecommendationItem(
            int rank,
            String developerId,
            String developerName,
            String developerTitle,
            double compositeScore,
            ConfidenceLevel confidence,
            Map<String, Double> dimensionScores,
            String explanation,
            String potentialConcerns
    ) {}

    public record Metadata(
            int candidatePoolSize,
            Instant processedAt,
            String llmProvider,
            long processingTimeMs
    ) {}

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_FAILED = "FAILED";
}
