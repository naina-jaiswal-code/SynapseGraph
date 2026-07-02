package com.synapsegraph.ai.scoring;

import org.springframework.stereotype.Component;

@Component
public class HistoricalPerformanceScorer implements DimensionScorer {

    public static final String DIMENSION_NAME = "historicalPerformance";

    private static final double NEUTRAL_SCORE = 50.0;
    private static final double RATING_WEIGHT = 0.7;
    private static final double COMPLETION_WEIGHT = 0.3;
    private static final double MAX_RATING = 5.0;
    private static final double ASSUMED_COMPLETION_RATE = 100.0;

    @Override
    public String getDimensionName() {
        return DIMENSION_NAME;
    }

    @Override
    public double score(ScoringContext context) {
        int assignmentCount = context.developerProfile().assignmentCount();
        Double avgRating = context.developerProfile().avgRating();

        if (assignmentCount == 0 || avgRating == null) {
            return NEUTRAL_SCORE;
        }

        double avgRatingMapped = avgRating / MAX_RATING * 100.0;
        return avgRatingMapped * RATING_WEIGHT + ASSUMED_COMPLETION_RATE * COMPLETION_WEIGHT;
    }
}
