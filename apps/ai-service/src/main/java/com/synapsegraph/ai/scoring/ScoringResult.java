package com.synapsegraph.ai.scoring;

import java.util.Map;

public record ScoringResult(
        String developerId,
        String developerName,
        String developerTitle,
        double compositeScore,
        ConfidenceLevel confidence,
        Map<String, Double> dimensionScores,
        double profileCompleteness
) {}
