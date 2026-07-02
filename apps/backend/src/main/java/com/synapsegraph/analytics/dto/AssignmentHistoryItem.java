package com.synapsegraph.analytics.dto;

import java.time.Instant;
import java.util.UUID;

public record AssignmentHistoryItem(
        UUID id,
        String taskTitle,
        String developerName,
        String status,
        double allocationPct,
        Instant assignedAt
) {
}
