package com.printpadi.domain;

/** Port of printing.models.PaperSize (TextChoices). */
public enum PaperSize {
    A4("a4", "A4"),
    A3("a3", "A3");

    private final String value;
    private final String label;

    PaperSize(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static PaperSize fromValue(String value) {
        for (PaperSize p : values()) {
            if (p.value.equals(value)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Unknown paper size: " + value);
    }
}
