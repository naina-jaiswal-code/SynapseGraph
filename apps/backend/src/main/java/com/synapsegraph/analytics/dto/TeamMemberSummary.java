package com.synapsegraph.analytics.dto;

import java.util.List;
import java.util.UUID;

public record TeamMemberSummary(
        UUID userId,
        String firstName,
        String lastName,
        String title,
        double bandwidthPct,
        List<String> topSkills,
        double completenessPct,
        String availability
) {
}
