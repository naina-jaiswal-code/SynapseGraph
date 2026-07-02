package com.synapsegraph.ai.dto;

import java.time.LocalDate;
import java.util.List;

public record TaskDetailsDto(
        String taskId,
        String title,
        String description,
        String domain,
        List<SkillRequirement> requiredSkills,
        String complexity,
        LocalDate startDate,
        LocalDate deadline
) {

    public record SkillRequirement(
            String skillId,
            String skillName,
            ProficiencyLevel minProficiency,
            double weight
    ) {}
}
