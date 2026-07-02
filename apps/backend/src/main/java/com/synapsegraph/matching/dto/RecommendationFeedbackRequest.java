package com.synapsegraph.matching.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record RecommendationFeedbackRequest(
        @NotBlank(message = "Feedback type is required")
        String feedbackType,

        String reason,

        UUID overrideDeveloperId
) {
}
