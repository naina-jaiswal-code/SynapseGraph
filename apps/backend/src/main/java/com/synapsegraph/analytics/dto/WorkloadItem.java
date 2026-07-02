package com.synapsegraph.analytics.dto;

import java.util.UUID;

public record WorkloadItem(
        UUID userId,
        String firstName,
        String lastName,
        double bandwidthPct,
        int activeAssignments,
        String availability
) {
}
