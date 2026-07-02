package com.synapsegraph.profile.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record InterestRequest(
        @NotNull(message = "Interest ID is required")
        UUID interestId
) {
}
