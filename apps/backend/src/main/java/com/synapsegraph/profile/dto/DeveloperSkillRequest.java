package com.synapsegraph.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DeveloperSkillRequest(
        @NotNull(message = "Skill ID is required")
        UUID skillId,

        @NotBlank(message = "Proficiency is required")
        String proficiency,

        BigDecimal yearsExperience,
        LocalDate lastUsedAt
) {
}
