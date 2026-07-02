package com.synapsegraph.matching.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record AssignmentRequest(
        @NotNull(message = "Developer id is required")
        UUID developerId,

        @DecimalMin(value = "0.0", message = "Allocation percentage must be at least 0.0")
        @DecimalMax(value = "100.0", message = "Allocation percentage must not exceed 100.0")
        BigDecimal allocationPct,

        String message
) {
}
