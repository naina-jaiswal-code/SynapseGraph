package com.synapsegraph.profile.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

public record CareerGoalRequest(
        @Size(max = 100, message = "Target role must not exceed 100 characters")
        String targetRole,

        List<String> desiredSkills,
        List<String> growthAreas,
        String notes
) {
}
