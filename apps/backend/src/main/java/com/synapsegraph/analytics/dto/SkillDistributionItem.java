package com.synapsegraph.analytics.dto;

public record SkillDistributionItem(
        String skillName,
        String category,
        int developerCount,
        String avgProficiency
) {
}
