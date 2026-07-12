package com.printpadi.domain;

/** Port of printing.models.Order.Status (TextChoices). */
public enum OrderStatus {
    PENDING_PAYMENT("pending_payment", "Pending payment"),
    PAID("paid", "Paid"),
    PRINTING("printing", "Printing"),
    READY_FOR_PICKUP("ready_for_pickup", "Ready for pickup"),
    OUT_FOR_DELIVERY("out_for_delivery", "Out for delivery"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled");

    private final String value;
    private final String label;

    OrderStatus(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static OrderStatus fromValue(String value) {
        for (OrderStatus s : values()) {
            if (s.value.equals(value)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown order status: " + value);
    }
}
