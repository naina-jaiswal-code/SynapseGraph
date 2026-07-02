package com.synapsegraph.analytics.dto;

import java.util.List;

public record TeamAnalyticsResponse(
        int totalMembers,
        int activeTasks,
        int pendingAssignments,
        int completedAssignments,
        double avgCompleteness,
        double avgBandwidth,
        List<TeamMemberSummary> members
) {
}
