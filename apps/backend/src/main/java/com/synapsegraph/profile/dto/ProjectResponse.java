package com.synapsegraph.profile.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        String name,
        String description,
        String role,
        LocalDate startDate,
        LocalDate endDate,
        String outcome,
        List<String> technologies
) {
}
