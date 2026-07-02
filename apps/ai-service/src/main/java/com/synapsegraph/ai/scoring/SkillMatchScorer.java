package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.ProficiencyLevel;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class SkillMatchScorer implements DimensionScorer {

    public static final String DIMENSION_NAME = "skillMatch";

    private static final double BONUS_ONE_LEVEL = 10.0;
    private static final double BONUS_TWO_LEVELS = 20.0;
    private static final double PARTIAL_CREDIT_FACTOR = 0.5;
    private static final double MAX_SCORE = 100.0;
    private static final double MAX_PROFICIENCY_NUMERIC = 100.0;
    private static final double NEUTRAL_SCORE = 50.0;
    private static final double DEFAULT_WEIGHT = 1.0;

    @Override
    public String getDimensionName() {
        return DIMENSION_NAME;
    }

    @Override
    public double score(ScoringContext context) {
        List<TaskDetailsDto.SkillRequirement> requiredSkills = context.taskDetails().requiredSkills();
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return NEUTRAL_SCORE;
        }

        Map<String, ProficiencyLevel> devSkillMap = buildDevSkillMap(context.developerProfile().skills());

        double totalContribution = 0.0;
        double totalWeight = 0.0;

        for (TaskDetailsDto.SkillRequirement reqSkill : requiredSkills) {
            double weight = reqSkill.weight() > 0 ? reqSkill.weight() : DEFAULT_WEIGHT;
            double contribution = computeSkillContribution(reqSkill, devSkillMap);
            totalContribution += contribution * weight;
            totalWeight += weight;
        }

        if (totalWeight == 0) {
            return NEUTRAL_SCORE;
        }

        double score = totalContribution / totalWeight * 100.0 / MAX_PROFICIENCY_NUMERIC;
        return Math.min(score, MAX_SCORE);
    }

    private Map<String, ProficiencyLevel> buildDevSkillMap(List<DeveloperProfileDto.Skill> devSkills) {
        Map<String, ProficiencyLevel> map = new HashMap<>();
        if (devSkills == null) {
            return map;
        }
        for (DeveloperProfileDto.Skill skill : devSkills) {
            if (skill.name() != null && skill.proficiency() != null) {
                map.put(skill.name().toLowerCase(), skill.proficiency());
            }
        }
        return map;
    }

    private double computeSkillContribution(
            TaskDetailsDto.SkillRequirement reqSkill,
            Map<String, ProficiencyLevel> devSkillMap
    ) {
        if (reqSkill.skillName() == null) {
            return 0.0;
        }

        ProficiencyLevel devProficiency = devSkillMap.get(reqSkill.skillName().toLowerCase());
        if (devProficiency == null) {
            return 0.0;
        }

        int devNumeric = devProficiency.getNumericValue();
        ProficiencyLevel minProf = reqSkill.minProficiency();

        if (minProf == null) {
            return devNumeric;
        }

        int comparison = devProficiency.ordinalDistance(minProf);

        if (comparison == 0) {
            return devNumeric;
        } else if (comparison > 0) {
            double bonus = comparison >= 2 ? BONUS_TWO_LEVELS : BONUS_ONE_LEVEL;
            return devNumeric + bonus;
        } else {
            return devNumeric * PARTIAL_CREDIT_FACTOR;
        }
    }
}
