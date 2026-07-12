package com.printpadi.domain;

/** Port of printing.models.Order.Fulfillment (TextChoices). */
public enum Fulfillment {
    PICKUP("pickup", "Pickup"),
    DELIVERY("delivery", "Delivery");

    private final String value;
    private final String label;

    Fulfillment(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static Fulfillment fromValue(String value) {
        for (Fulfillment f : values()) {
            if (f.value.equals(value)) {
                return f;
            }
        }
        throw new IllegalArgumentException("Unknown fulfillment: " + value);
    }
}
