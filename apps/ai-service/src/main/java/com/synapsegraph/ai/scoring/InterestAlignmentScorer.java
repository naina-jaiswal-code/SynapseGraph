package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class InterestAlignmentScorer implements DimensionScorer {

    public static final String DIMENSION_NAME = "interestAlignment";

    private static final double NEUTRAL_SCORE = 50.0;

    @Override
    public String getDimensionName() {
        return DIMENSION_NAME;
    }

    @Override
    public double score(ScoringContext context) {
        List<String> interests = context.developerProfile().interests();
        String domain = context.taskDetails().domain();

        if (domain == null || domain.isBlank()) {
            return NEUTRAL_SCORE;
        }

        if (interests == null || interests.isEmpty()) {
            return 0.0;
        }

        Set<String> domainKeywords = extractKeywords(domain);
        if (domainKeywords.isEmpty()) {
            return NEUTRAL_SCORE;
        }

        long matched = domainKeywords.stream()
                .filter(keyword -> interests.stream()
                        .anyMatch(interest ->
                                interest != null &&
                                interest.toLowerCase().contains(keyword)))
                .count();

        return (double) matched / domainKeywords.size() * 100.0;
    }

    private Set<String> extractKeywords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(w -> w.length() >= 3)
                .collect(Collectors.toSet());
    }
}
