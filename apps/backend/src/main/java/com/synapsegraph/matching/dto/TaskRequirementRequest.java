package com.synapsegraph.matching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record TaskRequirementRequest(
        @NotNull(message = "Skill id is required")
        UUID skillId,

        @NotBlank(message = "Minimum proficiency is required")
        String minProficiency,

        BigDecimal weight
) {
}
