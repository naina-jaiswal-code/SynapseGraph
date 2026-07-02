package com.synapsegraph.profile.dto;

import java.util.List;
import java.util.UUID;

public record CareerGoalResponse(
        UUID id,
        String targetRole,
        List<String> desiredSkills,
        List<String> growthAreas,
        String notes
) {
}
