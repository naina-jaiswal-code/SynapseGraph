package com.synapsegraph.profile.domain;

public enum ProficiencyLevel {
    BEGINNER(25),
    INTERMEDIATE(50),
    ADVANCED(75),
    EXPERT(100);

    private final int numericValue;

    ProficiencyLevel(int numericValue) {
        this.numericValue = numericValue;
    }

    public int getNumericValue() {
        return numericValue;
    }
}
