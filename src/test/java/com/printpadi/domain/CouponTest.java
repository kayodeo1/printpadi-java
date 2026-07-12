package com.printpadi.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ports the Coupon.discount_for assertions of DiscountTests. */
class CouponTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 7, 12);
    private static final BigDecimal SUBTOTAL = new BigDecimal("450");

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    @Test
    void percentDiscount() {
        Coupon c = new Coupon("SAVE10", CouponKind.PERCENT, new BigDecimal("10"));
        assertMoney("45.00", c.discountFor(SUBTOTAL, TODAY));
    }

    @Test
    void fixedDiscountCappedAtSubtotal() {
        Coupon c = new Coupon("MEGA", CouponKind.FIXED, new BigDecimal("100000"));
        assertMoney("450.00", c.discountFor(SUBTOTAL, TODAY));
    }

    @Test
    void expiredCouponRejected() {
        Coupon c = new Coupon("EXPIRED", CouponKind.PERCENT, new BigDecimal("10"));
        c.setExpiresOn(TODAY.minusDays(1));
        CouponInvalidException e = assertThrows(CouponInvalidException.class,
                () -> c.discountFor(SUBTOTAL, TODAY));
        assertTrue(e.getMessage().contains("expired"), e.getMessage());
    }

    @Test
    void usedUpCouponRejected() {
        Coupon c = new Coupon("USEDUP", CouponKind.PERCENT, new BigDecimal("10"));
        c.setMaxUses(1);
        c.setUses(1);
        CouponInvalidException e = assertThrows(CouponInvalidException.class,
                () -> c.discountFor(SUBTOTAL, TODAY));
        assertTrue(e.getMessage().contains("used up"), e.getMessage());
    }

    @Test
    void belowMinSubtotalRejected() {
        Coupon c = new Coupon("BIGONLY", CouponKind.PERCENT, new BigDecimal("10"));
        c.setMinSubtotal(new BigDecimal("100000"));
        CouponInvalidException e = assertThrows(CouponInvalidException.class,
                () -> c.discountFor(SUBTOTAL, TODAY));
        assertTrue(e.getMessage().contains("at least"), e.getMessage());
    }

    @Test
    void inactiveCouponRejected() {
        Coupon c = new Coupon("OFF", CouponKind.PERCENT, new BigDecimal("10"));
        c.setActive(false);
        CouponInvalidException e = assertThrows(CouponInvalidException.class,
                () -> c.discountFor(SUBTOTAL, TODAY));
        assertTrue(e.getMessage().contains("no longer active"), e.getMessage());
    }

    @Test
    void codeNormalizedOnPersistHook() {
        Coupon c = new Coupon("  save10 ", CouponKind.PERCENT, new BigDecimal("10"));
        c.normalizeCode();
        assertEquals("SAVE10", c.getCode());
    }
}
