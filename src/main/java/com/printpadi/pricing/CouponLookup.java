package com.printpadi.pricing;

import com.printpadi.domain.Coupon;

/**
 * Resolves a coupon by its (already normalized, upper-case) code, or returns null
 * when no such coupon exists — mirroring the {@code Coupon.DoesNotExist} branch of
 * pricing._best_discount.
 */
@FunctionalInterface
public interface CouponLookup {
    Coupon byCode(String code);
}
