package com.synapsegraph.profile.service;

import com.synapsegraph.profile.domain.Profile;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class ProfileCompletenessService {

    private static final double WEIGHT_BIO = 0.15;
    private static final double WEIGHT_SKILLS = 0.25;
    private static final double WEIGHT_INTERESTS = 0.10;
    private static final double WEIGHT_PROJECTS = 0.25;
    private static final double WEIGHT_AVAILABILITY = 0.10;
    private static final double WEIGHT_CAREER_GOALS = 0.15;

    public double calculate(Profile profile, boolean hasBandwidth) {
        double score = 0.0;

        if (profile.getBio() != null && !profile.getBio().isBlank()) {
            score += WEIGHT_BIO * 100;
        }

        Set<?> developerSkills = profile.getDeveloperSkills();
        if (developerSkills != null && !developerSkills.isEmpty()) {
            score += WEIGHT_SKILLS * 100;
        }

        Set<?> developerInterests = profile.getDeveloperInterests();
        if (developerInterests != null && !developerInterests.isEmpty()) {
            score += WEIGHT_INTERESTS * 100;
        }

        Set<?> projects = profile.getProjects();
        if (projects != null && !projects.isEmpty()) {
            score += WEIGHT_PROJECTS * 100;
        }

        if (hasBandwidth) {
            score += WEIGHT_AVAILABILITY * 100;
        }

        Set<?> careerGoals = profile.getCareerGoals();
        if (careerGoals != null && !careerGoals.isEmpty()) {
            score += WEIGHT_CAREER_GOALS * 100;
        }

        return score;
    }
}
