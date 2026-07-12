package com.printpadi.domain;

/** Port of printing.models.Coupon.Kind (TextChoices). */
public enum CouponKind {
    PERCENT("percent", "% off"),
    FIXED("fixed", "₦ off");

    private final String value;
    private final String label;

    CouponKind(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static CouponKind fromValue(String value) {
        for (CouponKind k : values()) {
            if (k.value.equals(value)) {
                return k;
            }
        }
        throw new IllegalArgumentException("Unknown coupon kind: " + value);
    }
}
