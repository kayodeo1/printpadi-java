package com.printpadi.domain;

/** Port of printing.models.Payment.Status (TextChoices). */
public enum PaymentStatus {
    PENDING("pending", "Pending"),
    SUCCESS("success", "Success"),
    FAILED("failed", "Failed");

    private final String value;
    private final String label;

    PaymentStatus(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static PaymentStatus fromValue(String value) {
        for (PaymentStatus s : values()) {
            if (s.value.equals(value)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown payment status: " + value);
    }
}
