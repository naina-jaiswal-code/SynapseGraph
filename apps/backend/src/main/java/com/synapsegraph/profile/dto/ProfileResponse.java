package com.synapsegraph.profile.dto;

import java.util.List;
import java.util.UUID;

public record ProfileResponse(
        UUID userId,
        String firstName,
        String lastName,
        String title,
        String bio,
        String location,
        String timezone,
        String avatarUrl,
        String linkedinUrl,
        String githubUsername,
        double completenessPct,
        List<DeveloperSkillResponse> skills,
        List<String> interests,
        List<ProjectResponse> projects,
        CareerGoalResponse careerGoal,
        BandwidthResponse bandwidth,
        List<AvailabilityWindowResponse> availabilityWindows
) {
}
