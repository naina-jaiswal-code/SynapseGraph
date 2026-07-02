package com.synapsegraph.profile.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record BandwidthRequest(
        @NotNull(message = "Current percentage is required")
        @DecimalMin(value = "0.0", message = "Current percentage must be at least 0.0")
        @DecimalMax(value = "100.0", message = "Current percentage must not exceed 100.0")
        BigDecimal currentPct,

        boolean autoCalculated
) {
}
