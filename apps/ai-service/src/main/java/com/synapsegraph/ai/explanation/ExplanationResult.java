package com.synapsegraph.ai.explanation;

public record ExplanationResult(
        String explanation,
        String potentialConcerns
) {

    public static ExplanationResult of(String explanation) {
        return new ExplanationResult(explanation, null);
    }
}
