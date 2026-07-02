package com.synapsegraph.matching.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record RecommendationResponse(
        UUID id,
        int rank,
        UUID developerId,
        String developerName,
        String developerTitle,
        double compositeScore,
        String confidence,
        Map<String, Double> dimensionScores,
        String explanation,
        String potentialConcerns,
        String status,
        boolean shortlisted,
        Instant generatedAt
) {
}
