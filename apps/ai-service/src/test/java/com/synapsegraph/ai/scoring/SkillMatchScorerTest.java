package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.ProficiencyLevel;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("SkillMatchScorer")
class SkillMatchScorerTest {

    private static final String DIMENSION_NAME = "skillMatch";
    private static final double SCORE_TOLERANCE = 0.01;

    private final SkillMatchScorer scorer = new SkillMatchScorer();

    private DeveloperProfileDto developerWithSkills(DeveloperProfileDto.Skill... skills) {
        return new DeveloperProfileDto(
                "dev-1", "Test Developer", "Engineer",
                List.of(skills),
                List.of(), List.of(), List.of(),
                100.0, List.of(), null, 0);
    }

    private TaskDetailsDto taskRequiring(String skillName, ProficiencyLevel minProficiency) {
        TaskDetailsDto.SkillRequirement requirement = new TaskDetailsDto.SkillRequirement(
                skillName, skillName, minProficiency, 1.0);
        return new TaskDetailsDto(
                "task-1", "Test Task", "Description", "domain",
                List.of(requirement), "MEDIUM",
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 10, 15));
    }

    private ScoringContext context(DeveloperProfileDto developer, TaskDetailsDto task) {
        return ScoringContext.of(developer, task, Map.of(DIMENSION_NAME, 1.0));
    }

    @Nested
    @DisplayName("score()")
    class Score {

        @Test
        @DisplayName("should return 75 when developer has exact required proficiency")
        void shouldReturnExactMatchScore() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Java", ProficiencyLevel.ADVANCED));
            TaskDetailsDto task = taskRequiring("Java", ProficiencyLevel.ADVANCED);

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(75.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 100 when developer exceeds minimum by one level")
        void shouldReturnExceedingMatchOneLevel() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Java", ProficiencyLevel.EXPERT));
            TaskDetailsDto task = taskRequiring("Java", ProficiencyLevel.ADVANCED);

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(100.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 100 when developer exceeds minimum by two levels (capped)")
        void shouldReturnExceedingMatchTwoLevelsCapped() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Java", ProficiencyLevel.EXPERT));
            TaskDetailsDto task = taskRequiring("Java", ProficiencyLevel.INTERMEDIATE);

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(100.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 0 when developer is missing a required skill")
        void shouldReturnZeroForMissingSkill() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Python", ProficiencyLevel.ADVANCED));
            TaskDetailsDto task = taskRequiring("Java", ProficiencyLevel.ADVANCED);

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(0.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 12.5 when developer is below minimum proficiency (partial credit)")
        void shouldReturnPartialCreditForBelowMinimum() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Java", ProficiencyLevel.BEGINNER));
            TaskDetailsDto task = taskRequiring("Java", ProficiencyLevel.ADVANCED);

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(12.5, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return weighted average for multiple skills with mixed results")
        void shouldReturnWeightedAverageForMultipleSkills() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Java", ProficiencyLevel.EXPERT),
                    new DeveloperProfileDto.Skill("Python", ProficiencyLevel.BEGINNER));
            TaskDetailsDto task = new TaskDetailsDto(
                    "task-1", "Test Task", "Description", "domain",
                    List.of(
                            new TaskDetailsDto.SkillRequirement("Java", "Java",
                                    ProficiencyLevel.INTERMEDIATE, 1.0),
                            new TaskDetailsDto.SkillRequirement("Python", "Python",
                                    ProficiencyLevel.INTERMEDIATE, 1.0)
                    ),
                    "MEDIUM",
                    LocalDate.of(2026, 8, 1), LocalDate.of(2026, 10, 15));

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(66.25, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 50 (neutral) when no required skills")
        void shouldReturnNeutralWhenNoRequiredSkills() {
            DeveloperProfileDto developer = developerWithSkills(
                    new DeveloperProfileDto.Skill("Java", ProficiencyLevel.ADVANCED));
            TaskDetailsDto task = new TaskDetailsDto(
                    "task-1", "Test Task", "Description", "domain",
                    List.of(), "MEDIUM",
                    LocalDate.of(2026, 8, 1), LocalDate.of(2026, 10, 15));

            double result = scorer.score(context(developer, task));

            assertThat(result).isCloseTo(50.0, within(SCORE_TOLERANCE));
        }
    }

    @Test
    @DisplayName("should return 'skillMatch' as dimension name")
    void shouldReturnCorrectDimensionName() {
        assertThat(scorer.getDimensionName()).isEqualTo(DIMENSION_NAME);
    }
}
