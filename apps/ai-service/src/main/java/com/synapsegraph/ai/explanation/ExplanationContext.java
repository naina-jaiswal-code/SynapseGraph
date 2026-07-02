package com.synapsegraph.ai.explanation;

import java.util.List;
import java.util.Map;

public record ExplanationContext(
        String developerName,
        String developerTitle,
        String taskTitle,
        String taskDescription,
        Map<String, Double> dimensionScores,
        List<String> recentProjects,
        List<String> careerGoals,
        double bandwidthPct
) {

    public static ExplanationContext of(
            String developerName,
            String developerTitle,
            String taskTitle,
            String taskDescription,
            Map<String, Double> dimensionScores,
            List<String> recentProjects,
            List<String> careerGoals,
            double bandwidthPct
    ) {
        return new ExplanationContext(
                developerName, developerTitle, taskTitle, taskDescription,
                dimensionScores, recentProjects, careerGoals, bandwidthPct);
    }
}
