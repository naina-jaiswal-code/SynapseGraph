package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class BandwidthAvailabilityScorer implements DimensionScorer {

    public static final String DIMENSION_NAME = "bandwidthAvailability";

    private static final double LOW_BANDWIDTH_THRESHOLD = 20.0;
    private static final double LOW_BANDWIDTH_PENALTY = 0.3;
    private static final double HIGH_BANDWIDTH_THRESHOLD = 80.0;
    private static final double HIGH_BANDWIDTH_SCORE = 100.0;
    private static final double UNAVAILABLE_SCORE = 0.0;

    @Override
    public String getDimensionName() {
        return DIMENSION_NAME;
    }

    @Override
    public double score(ScoringContext context) {
        DeveloperProfileDto developer = context.developerProfile();

        if (isUnavailable(developer.availabilityWindows(),
                context.taskDetails().startDate(),
                context.taskDetails().deadline())) {
            return UNAVAILABLE_SCORE;
        }

        double bandwidth = developer.bandwidthPct();

        if (bandwidth < LOW_BANDWIDTH_THRESHOLD) {
            return bandwidth * LOW_BANDWIDTH_PENALTY;
        }

        if (bandwidth >= HIGH_BANDWIDTH_THRESHOLD) {
            return HIGH_BANDWIDTH_SCORE;
        }

        return bandwidth;
    }

    private boolean isUnavailable(
            List<DeveloperProfileDto.AvailabilityWindow> windows,
            LocalDate taskStart,
            LocalDate taskEnd
    ) {
        if (windows == null || windows.isEmpty()) {
            return false;
        }
        if (taskStart == null || taskEnd == null) {
            return false;
        }

        return windows.stream()
                .anyMatch(window -> !window.available()
                        && window.startDate() != null
                        && window.endDate() != null
                        && overlaps(window.startDate(), window.endDate(), taskStart, taskEnd));
    }

    private boolean overlaps(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        return !start1.isAfter(end2) && !end1.isBefore(start2);
    }
}
