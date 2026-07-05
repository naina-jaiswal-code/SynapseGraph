package com.synapsegraph.matching.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TaskRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @Size(max = 100, message = "Domain must not exceed 100 characters")
        String domain,

        @NotBlank(message = "Complexity is required")
        String complexity,

        LocalDate startDate,

        LocalDate deadline,

        Integer estimatedDurationDays,

        @Valid
        List<TaskRequirementRequest> requirements,

        String githubRepoFullName
) {
}
