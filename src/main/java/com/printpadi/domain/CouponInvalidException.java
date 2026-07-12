package com.printpadi.domain;

/**
 * Port of {@code Coupon.Invalid}: raised with a customer-readable reason when a
 * coupon cannot be applied (inactive, expired, used up, subtotal too low).
 */
public class CouponInvalidException extends RuntimeException {
    public CouponInvalidException(String reason) {
        super(reason);
    }
}
