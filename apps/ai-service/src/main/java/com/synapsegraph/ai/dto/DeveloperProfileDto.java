package com.synapsegraph.ai.dto;

import java.time.LocalDate;
import java.util.List;

public record DeveloperProfileDto(
        String developerId,
        String name,
        String title,
        List<Skill> skills,
        List<String> interests,
        List<Project> projects,
        List<String> careerGoals,
        double bandwidthPct,
        List<AvailabilityWindow> availabilityWindows,
        Double avgRating,
        int assignmentCount
) {

    public record Skill(
            String name,
            ProficiencyLevel proficiency
    ) {}

    public record Project(
            String name,
            String description,
            List<String> technologies,
            List<String> tags,
            String domain
    ) {}

    public record AvailabilityWindow(
            LocalDate startDate,
            LocalDate endDate,
            boolean available
    ) {}
}
