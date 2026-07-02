package com.synapsegraph.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProjectRequest(
        @NotBlank(message = "Project name is required")
        @Size(max = 200, message = "Project name must not exceed 200 characters")
        String name,

        String description,

        @Size(max = 100, message = "Role must not exceed 100 characters")
        String role,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        LocalDate endDate,

        String outcome,

        List<UUID> technologyIds
) {
}
