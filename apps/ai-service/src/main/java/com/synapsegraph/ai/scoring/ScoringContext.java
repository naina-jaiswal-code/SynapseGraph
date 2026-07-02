package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.TaskDetailsDto;

import java.util.Map;

public record ScoringContext(
        DeveloperProfileDto developerProfile,
        TaskDetailsDto taskDetails,
        Map<String, Double> weights
) {

    public static ScoringContext of(
            DeveloperProfileDto developerProfile,
            TaskDetailsDto taskDetails,
            Map<String, Double> weights
    ) {
        return new ScoringContext(developerProfile, taskDetails, weights);
    }

    public double getWeight(String dimensionName) {
        if (weights == null) {
            return 0.0;
        }
        return weights.getOrDefault(dimensionName, 0.0);
    }
}
