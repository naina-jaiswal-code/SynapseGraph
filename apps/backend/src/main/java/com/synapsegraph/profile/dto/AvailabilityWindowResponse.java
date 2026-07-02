package com.synapsegraph.profile.dto;

import java.time.LocalDate;
import java.util.UUID;

public record AvailabilityWindowResponse(
        UUID id,
        LocalDate startDate,
        LocalDate endDate,
        String reason
) {
}
