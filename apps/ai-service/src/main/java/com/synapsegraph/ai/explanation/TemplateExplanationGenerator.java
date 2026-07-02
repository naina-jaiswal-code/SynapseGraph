package com.synapsegraph.ai.explanation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TemplateExplanationGenerator implements ExplanationGenerator {

    private static final Logger log = LoggerFactory.getLogger(TemplateExplanationGenerator.class);

    private static final String CONCERN_SCORE_THRESHOLD = "50";
    private static final double CONCERN_THRESHOLD = 50.0;

    private static final String TEMPLATE_HEADER =
            "%s is a strong match for this task. Key strengths:";
    private static final String TEMPLATE_SCORE_LINE = "- %s: %.0f%%";
    private static final String TEMPLATE_FOOTER =
            "\n\n[Note: AI explanation generation is temporarily unavailable. Showing summary scores.]";
    private static final String CONCERN_PREFIX =
            "The following dimensions scored below %s: ";

    @Override
    public ExplanationResult generate(ExplanationContext context) {
        log.debug("Generating template explanation for developer '{}'", context.developerName());

        StringBuilder sb = new StringBuilder();
        sb.append(TEMPLATE_HEADER.formatted(
                context.developerName() != null ? context.developerName() : "The developer"));

        Map<String, Double> scores = context.dimensionScores();
        if (scores != null && !scores.isEmpty()) {
            scores.forEach((dimension, score) ->
                    sb.append("\n").append(TEMPLATE_SCORE_LINE.formatted(
                            humanizeDimension(dimension), score)));
        }

        sb.append(TEMPLATE_FOOTER);

        String potentialConcerns = generateConcerns(scores);

        return new ExplanationResult(sb.toString(), potentialConcerns);
    }

    private String generateConcerns(Map<String, Double> scores) {
        if (scores == null || scores.isEmpty()) {
            return null;
        }

        var lowScoring = scores.entrySet().stream()
                .filter(entry -> entry.getValue() < CONCERN_THRESHOLD)
                .map(entry -> humanizeDimension(entry.getKey()))
                .sorted()
                .collect(Collectors.toList());

        if (lowScoring.isEmpty()) {
            return null;
        }

        return CONCERN_PREFIX.formatted(CONCERN_SCORE_THRESHOLD) + String.join(", ", lowScoring);
    }

    private String humanizeDimension(String dimensionName) {
        if (dimensionName == null || dimensionName.isBlank()) {
            return dimensionName;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < dimensionName.length(); i++) {
            char c = dimensionName.charAt(i);
            if (i == 0) {
                result.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                result.append(' ').append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
