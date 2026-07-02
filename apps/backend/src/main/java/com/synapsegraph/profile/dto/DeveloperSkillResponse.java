package com.synapsegraph.profile.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DeveloperSkillResponse(
        UUID id,
        UUID skillId,
        String skillName,
        String category,
        String proficiency,
        BigDecimal yearsExperience,
        LocalDate lastUsedAt
) {
}
