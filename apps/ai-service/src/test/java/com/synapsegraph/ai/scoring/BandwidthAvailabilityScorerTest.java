package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("BandwidthAvailabilityScorer")
class BandwidthAvailabilityScorerTest {

    private static final String DIMENSION_NAME = "bandwidthAvailability";
    private static final double SCORE_TOLERANCE = 0.01;
    private static final LocalDate TASK_START = LocalDate.of(2026, 8, 1);
    private static final LocalDate TASK_DEADLINE = LocalDate.of(2026, 10, 15);

    private final BandwidthAvailabilityScorer scorer = new BandwidthAvailabilityScorer();

    private DeveloperProfileDto developerWithBandwidth(double bandwidthPct) {
        return new DeveloperProfileDto(
                "dev-1", "Test Developer", "Engineer",
                List.of(), List.of(), List.of(), List.of(),
                bandwidthPct, List.of(), null, 0);
    }

    private DeveloperProfileDto developerWithBandwidthAndWindows(
            double bandwidthPct,
            DeveloperProfileDto.AvailabilityWindow... windows
    ) {
        return new DeveloperProfileDto(
                "dev-1", "Test Developer", "Engineer",
                List.of(), List.of(), List.of(), List.of(),
                bandwidthPct, List.of(windows), null, 0);
    }

    private TaskDetailsDto taskWithTimeline() {
        return new TaskDetailsDto(
                "task-1", "Test Task", "Description", "domain",
                List.of(), "MEDIUM", TASK_START, TASK_DEADLINE);
    }

    private ScoringContext context(DeveloperProfileDto developer) {
        return ScoringContext.of(developer, taskWithTimeline(), Map.of(DIMENSION_NAME, 1.0));
    }

    @Nested
    @DisplayName("score()")
    class Score {

        @Test
        @DisplayName("should return 100 when bandwidth is 100% (fully available)")
        void shouldReturn100ForFullBandwidth() {
            DeveloperProfileDto developer = developerWithBandwidth(100.0);

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(100.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 100 when bandwidth is at or above 80% threshold")
        void shouldReturn100ForHighBandwidth() {
            DeveloperProfileDto developer = developerWithBandwidth(80.0);

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(100.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 4.5 when bandwidth is 15% (low bandwidth penalty)")
        void shouldReturnPenalizedScoreForLowBandwidth() {
            DeveloperProfileDto developer = developerWithBandwidth(15.0);

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(4.5, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 0 when developer is in unavailable period overlapping task")
        void shouldReturnZeroForUnavailablePeriod() {
            DeveloperProfileDto developer = developerWithBandwidthAndWindows(100.0,
                    new DeveloperProfileDto.AvailabilityWindow(
                            LocalDate.of(2026, 9, 1),
                            LocalDate.of(2026, 9, 30),
                            false));

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(0.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 50 when bandwidth is 50% (partial, no penalty)")
        void shouldReturn50ForPartialBandwidth() {
            DeveloperProfileDto developer = developerWithBandwidth(50.0);

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(50.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 20 when bandwidth is exactly 20% (no penalty at threshold)")
        void shouldReturn20AtThreshold() {
            DeveloperProfileDto developer = developerWithBandwidth(20.0);

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(20.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should not return 0 when unavailable window does not overlap task timeline")
        void shouldNotPenalizeNonOverlappingUnavailableWindow() {
            DeveloperProfileDto developer = developerWithBandwidthAndWindows(80.0,
                    new DeveloperProfileDto.AvailabilityWindow(
                            LocalDate.of(2026, 11, 1),
                            LocalDate.of(2026, 12, 1),
                            false));

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(100.0, within(SCORE_TOLERANCE));
        }

        @Test
        @DisplayName("should return 6.0 when bandwidth is 20% with low penalty")
        void shouldReturnPenalizedScoreAtLowThreshold() {
            DeveloperProfileDto developer = developerWithBandwidth(20.0 - 0.01);

            double result = scorer.score(context(developer));

            assertThat(result).isCloseTo(6.0, within(0.1));
        }
    }

    @Test
    @DisplayName("should return 'bandwidthAvailability' as dimension name")
    void shouldReturnCorrectDimensionName() {
        assertThat(scorer.getDimensionName()).isEqualTo(DIMENSION_NAME);
    }
}
