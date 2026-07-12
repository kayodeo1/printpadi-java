package com.printpadi.domain;

/** Port of printing.models.Color (TextChoices). DB values match Django exactly. */
public enum Color {
    BW("bw", "Black & white"),
    COLOR("color", "Colour"),
    MIXED("mixed", "Mixed (colour pages only)");

    private final String value;
    private final String label;

    Color(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static Color fromValue(String value) {
        for (Color c : values()) {
            if (c.value.equals(value)) {
                return c;
            }
        }
        throw new IllegalArgumentException("Unknown color: " + value);
    }
}
