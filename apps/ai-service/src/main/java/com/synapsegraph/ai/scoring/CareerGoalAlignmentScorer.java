package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CareerGoalAlignmentScorer implements DimensionScorer {

    public static final String DIMENSION_NAME = "careerGoalAlignment";

    private static final double NEUTRAL_SCORE = 50.0;
    private static final double MAX_SCORE = 100.0;
    private static final double BASE_SCORE_MAX = 60.0;
    private static final double DESIRED_SKILL_BONUS = 20.0;
    private static final double TARGET_ROLE_BONUS = 20.0;

    @Override
    public String getDimensionName() {
        return DIMENSION_NAME;
    }

    @Override
    public double score(ScoringContext context) {
        List<String> careerGoals = context.developerProfile().careerGoals();
        if (careerGoals == null || careerGoals.isEmpty()) {
            return NEUTRAL_SCORE;
        }

        Set<String> taskKeywords = extractKeywords(
                context.taskDetails().description() + " " + context.taskDetails().domain());
        Set<String> taskTitleKeywords = extractKeywords(context.taskDetails().title());
        List<String> requiredSkillNames = extractRequiredSkillNames(context.taskDetails());

        double maxScore = 0.0;
        for (String goal : careerGoals) {
            double score = computeGoalAlignment(goal, taskKeywords, taskTitleKeywords, requiredSkillNames);
            maxScore = Math.max(maxScore, score);
        }

        return Math.min(maxScore, MAX_SCORE);
    }

    private double computeGoalAlignment(
            String goal,
            Set<String> taskKeywords,
            Set<String> taskTitleKeywords,
            List<String> requiredSkillNames
    ) {
        Set<String> goalKeywords = extractKeywords(goal);
        if (goalKeywords.isEmpty()) {
            return 0.0;
        }

        long overlap = goalKeywords.stream()
                .filter(taskKeywords::contains)
                .count();
        double baseScore = BASE_SCORE_MAX * ((double) overlap / goalKeywords.size());

        boolean mentionsDesiredSkill = requiredSkillNames.stream()
                .anyMatch(goalKeywords::contains);
        if (mentionsDesiredSkill) {
            baseScore += DESIRED_SKILL_BONUS;
        }

        boolean mentionsTargetRole = goalKeywords.stream()
                .anyMatch(taskTitleKeywords::contains);
        if (mentionsTargetRole) {
            baseScore += TARGET_ROLE_BONUS;
        }

        return baseScore;
    }

    private List<String> extractRequiredSkillNames(TaskDetailsDto taskDetails) {
        List<TaskDetailsDto.SkillRequirement> requiredSkills = taskDetails.requiredSkills();
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return List.of();
        }
        return requiredSkills.stream()
                .map(req -> req.skillName().toLowerCase())
                .collect(Collectors.toList());
    }

    private Set<String> extractKeywords(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(w -> w.length() >= 3)
                .collect(Collectors.toSet());
    }
}
