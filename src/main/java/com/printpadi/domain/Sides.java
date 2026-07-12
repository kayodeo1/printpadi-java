package com.printpadi.domain;

/** Port of printing.models.Sides (TextChoices). */
public enum Sides {
    SINGLE("single", "One side of the paper"),
    DOUBLE("double", "Both sides (duplex)");

    private final String value;
    private final String label;

    Sides(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static Sides fromValue(String value) {
        for (Sides s : values()) {
            if (s.value.equals(value)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown sides: " + value);
    }
}
