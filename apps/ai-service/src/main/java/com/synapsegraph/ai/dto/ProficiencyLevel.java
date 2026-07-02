package com.synapsegraph.ai.dto;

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

    public int ordinalDistance(ProficiencyLevel other) {
        return this.ordinal() - other.ordinal();
    }

    public static ProficiencyLevel fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ProficiencyLevel.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
