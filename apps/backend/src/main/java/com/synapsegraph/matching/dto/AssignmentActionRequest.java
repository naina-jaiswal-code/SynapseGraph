package com.synapsegraph.matching.dto;

public record AssignmentActionRequest(
        String reason,
        String outcomeSummary,
        Integer performanceRating
) {
}
