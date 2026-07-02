package com.synapsegraph.analytics.dto;

public record SkillGapItem(
        String skillName,
        int requiredCount,
        int availableCount,
        int gap
) {
}
