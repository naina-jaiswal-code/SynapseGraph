package com.synapsegraph.ai.scoring;

public interface DimensionScorer {

    String getDimensionName();

    double score(ScoringContext context);
}
