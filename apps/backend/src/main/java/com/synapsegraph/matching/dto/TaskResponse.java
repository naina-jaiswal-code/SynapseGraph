package com.synapsegraph.matching.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        String title,
        String description,
        String domain,
        String complexity,
        String status,
        UUID createdBy,
        LocalDate startDate,
        LocalDate deadline,
        Integer estimatedDurationDays,
        UUID assignedTo,
        List<TaskRequirementResponse> requirements,
        String recommendationStatus,
        String externalRef,
        String externalSource,
        Instant createdAt
) {
}
