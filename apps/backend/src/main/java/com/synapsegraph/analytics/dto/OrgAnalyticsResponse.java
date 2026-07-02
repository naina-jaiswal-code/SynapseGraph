package com.synapsegraph.analytics.dto;

public record OrgAnalyticsResponse(
        int totalDevelopers,
        int totalManagers,
        int totalAdmins,
        double avgProfileCompleteness,
        int totalTasks,
        int activeTasks,
        int totalAssignments,
        int completedAssignments
) {
}
