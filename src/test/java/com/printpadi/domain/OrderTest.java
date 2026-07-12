package com.printpadi.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ports the Order-level business-logic assertions of printing/tests.py:
 * next_payment_reference (WebhookTests), the kobo underpayment guard and
 * coupon-uses-on-payment (DiscountTests), and the reopen-clears-purge rule.
 */
class OrderTest {

    private Order pendingOrder(String total) {
        Order o = new Order();
        o.setReference("ABCD2345");
        o.setCustomerName("Ada");
        o.setCustomerPhone("08012345678");
        o.setFulfillment(Fulfillment.PICKUP);
        o.setSubtotal(new BigDecimal(total));
        o.setTotal(new BigDecimal(total));
        return o;
    }

    @Test
    void referenceGeneratorUsesSafeAlphabet() {
        String ref = Order.makeReference();
        assertEquals(8, ref.length());
        assertTrue(ref.chars().allMatch(ch -> Order.REFERENCE_ALPHABET.indexOf(ch) >= 0), ref);
    }

    @Test
    void paymentReferencesAreUniquePerAttempt() {
        Order o = pendingOrder("100");
        assertEquals("ABCD2345", o.nextPaymentReference());
        o.addPayment(new Payment(o, o.nextPaymentReference(), new BigDecimal("100")));
        assertEquals("ABCD2345-2", o.nextPaymentReference());
        o.addPayment(new Payment(o, o.nextPaymentReference(), new BigDecimal("100")));
        assertEquals("ABCD2345-3", o.nextPaymentReference());
    }

    @Test
    void underpaidConfirmationIsIgnored() {
        Order o = pendingOrder("100"); // total = 100 -> 10000 kobo
        assertFalse(o.markPaid(500L), "500 kobo is under the 10000 needed");
        assertEquals(OrderStatus.PENDING_PAYMENT, o.getStatus());
    }

    @Test
    void exactPaymentMarksPaid() {
        Order o = pendingOrder("100");
        assertTrue(o.markPaid(10000L));
        assertEquals(OrderStatus.PAID, o.getStatus());
    }

    @Test
    void nullAmountSkipsKoboCheck() {
        Order o = pendingOrder("100");
        assertTrue(o.markPaid(null)); // simulated pay path sends no amount
        assertEquals(OrderStatus.PAID, o.getStatus());
    }

    @Test
    void couponUsesIncrementOnlyOnPaymentAndIdempotently() {
        Order o = pendingOrder("100");
        Coupon coupon = new Coupon("ONCE", CouponKind.PERCENT, new BigDecimal("10"));
        coupon.setMaxUses(5);
        o.setCoupon(coupon);

        assertEquals(0, coupon.getUses()); // order created but unpaid
        assertTrue(o.markPaid(null));
        assertEquals(1, coupon.getUses());
        // idempotent: paying again must not double-count
        assertFalse(o.markPaid(null));
        assertEquals(1, coupon.getUses());
    }

    @Test
    void reopeningCompletedOrderStopsPurgeClock() {
        Order o = pendingOrder("100");
        Instant now = Instant.now();
        o.changeStatus(OrderStatus.COMPLETED, now);
        assertEquals(OrderStatus.COMPLETED, o.getStatus());
        assertNotNull(o.getCompletedAt()); // 24h clock started

        o.changeStatus(OrderStatus.PRINTING, now); // reopened before purge
        assertEquals(OrderStatus.PRINTING, o.getStatus());
        assertNull(o.getCompletedAt()); // clock stopped
    }

    @Test
    void reopenAfterPurgeKeepsCompletedAt() {
        Order o = pendingOrder("100");
        Instant now = Instant.now();
        o.changeStatus(OrderStatus.COMPLETED, now);
        o.setFilesPurged(true);
        o.changeStatus(OrderStatus.PRINTING, now);
        assertNotNull(o.getCompletedAt()); // already purged -> not touched
    }

    @Test
    void whatsappNumberInInternationalFormat() {
        Order o = pendingOrder("100");
        assertEquals("2348012345678", o.getWhatsappNumber());
    }
}
