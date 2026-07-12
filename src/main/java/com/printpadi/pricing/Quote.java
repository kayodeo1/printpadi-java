package com.printpadi.pricing;

import com.printpadi.domain.Coupon;

import java.math.BigDecimal;
import java.util.List;

/**
 * Result of pricing.quote() — the single source of truth the customer sees and is
 * charged. {@code coupon} is the applied coupon (null if none won); {@code couponError}
 * is a customer-readable reason an entered code was not applied (null if fine).
 */
public record Quote(
        List<BigDecimal> lines,
        BigDecimal subtotal,
        BigDecimal discount,
        String discountLabel,
        Coupon coupon,
        String couponError,
        BigDecimal serviceFee,
        BigDecimal deliveryFee,
        BigDecimal total) {
}
