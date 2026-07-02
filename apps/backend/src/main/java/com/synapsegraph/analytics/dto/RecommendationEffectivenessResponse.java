package com.synapsegraph.analytics.dto;

public record RecommendationEffectivenessResponse(
        int totalRecommendations,
        double top1AcceptanceRate,
        double top3AcceptanceRate,
        double overrideRate
) {
}
