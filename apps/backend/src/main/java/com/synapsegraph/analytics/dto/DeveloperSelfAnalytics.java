package com.synapsegraph.analytics.dto;

public record DeveloperSelfAnalytics(
        double profileCompletenessPct,
        int totalAssignments,
        int activeAssignments,
        int completedAssignments,
        double recommendationMatchRate
) {
}
