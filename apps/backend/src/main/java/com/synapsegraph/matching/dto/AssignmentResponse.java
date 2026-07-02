package com.synapsegraph.matching.dto;

import java.time.Instant;
import java.util.UUID;

public record AssignmentResponse(
        UUID id,
        UUID taskId,
        String taskTitle,
        UUID developerId,
        String developerName,
        UUID managerId,
        String managerName,
        String status,
        double allocationPct,
        String message,
        String declineReason,
        String outcomeSummary,
        Integer performanceRating,
        Instant assignedAt,
        Instant acceptedAt,
        Instant completedAt
) {
}
