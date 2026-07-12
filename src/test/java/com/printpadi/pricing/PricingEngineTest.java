package com.printpadi.pricing;

import com.printpadi.domain.Color;
import com.printpadi.domain.Coupon;
import com.printpadi.domain.CouponKind;
import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.PaperSize;
import com.printpadi.domain.Sides;
import com.printpadi.domain.SiteSetting;
import com.printpadi.domain.VolumeDiscount;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ports the pricing / coupon / discount assertions of printing/tests.py
 * (OrderFlowTests + DiscountTests) against the stateless engine.
 */
class PricingEngineTest {

    private final PricingEngine engine = new PricingEngine();
    private static final LocalDate TODAY = LocalDate.of(2026, 7, 12);

    /** Mirror of the STARTER_RATES seed migration (printing/migrations/0002). */
    private static RateLookup starterRates() {
        Map<String, BigDecimal> rates = Map.of(
                "bw/a4/single", new BigDecimal("50"),
                "bw/a4/double", new BigDecimal("45"),
                "color/a4/single", new BigDecimal("150"),
                "color/a4/double", new BigDecimal("140"),
                "bw/a3/single", new BigDecimal("100"),
                "color/a3/single", new BigDecimal("300"));
        return (color, paper, sides) -> {
            String key = color.getValue() + "/" + paper.getValue() + "/" + sides.getValue();
            BigDecimal rate = rates.get(key);
            if (rate == null) {
                throw new NoRateConfiguredException("No active price for " + key);
            }
            return rate;
        };
    }

    /** The two OPTIONS_DATA jobs: 3p bw a4 single ×2 (=300) + 1p color a4 single ×1 (=150). */
    private static List<JobSpec> optionsJobs() {
        return List.of(
                JobSpec.of(3, Color.BW, PaperSize.A4, Sides.SINGLE, 2),
                JobSpec.of(1, Color.COLOR, PaperSize.A4, Sides.SINGLE, 1));
    }

    private static SiteSetting siteWithServiceCharge(String percent) {
        SiteSetting s = new SiteSetting();
        s.setServiceChargePercent(new BigDecimal(percent));
        return s;
    }

    private static CouponLookup couponsFrom(Coupon... coupons) {
        return code -> {
            for (Coupon c : coupons) {
                if (c.getCode().equals(code)) {
                    return c;
                }
            }
            return null;
        };
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    private Quote quote(List<JobSpec> jobs, Fulfillment fulfillment, DeliveryZone zone,
                        String couponCode, List<VolumeDiscount> volumes, SiteSetting site,
                        Coupon... coupons) {
        return engine.quote(jobs, fulfillment, zone, null, couponCode, starterRates(),
                volumes, couponsFrom(coupons), site, TODAY);
    }

    // --- OrderFlowTests -------------------------------------------------

    @Test
    void totalsComputedServerSide() {
        DeliveryZone campus = new DeliveryZone("Campus", new BigDecimal("500"));
        Quote q = quote(optionsJobs(), Fulfillment.DELIVERY, campus, "", List.of(),
                siteWithServiceCharge("0"));
        assertMoney("450", q.subtotal());
        assertMoney("500", q.deliveryFee());
        assertMoney("950", q.total());
    }

    @Test
    void pickupHasNoDeliveryFee() {
        Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, "", List.of(),
                siteWithServiceCharge("0"));
        assertMoney("0", q.deliveryFee());
        assertMoney("450", q.total());
    }

    @Test
    void mixedColourPricing() {
        // essay: 2 colour ×150 + 1 bw ×50 = 350/copy ×2 = 700; + 150 png = 850
        JobSpec essay = new JobSpec(3, Color.MIXED, PaperSize.A4, Sides.SINGLE, 2, List.of(1, 3));
        JobSpec png = JobSpec.of(1, Color.COLOR, PaperSize.A4, Sides.SINGLE, 1);
        Quote q = quote(List.of(essay, png), Fulfillment.PICKUP, null, "", List.of(),
                siteWithServiceCharge("0"));
        assertMoney("850", q.subtotal());
        assertMoney("700", q.lines().get(0));
    }

    // --- DiscountTests --------------------------------------------------

    @Test
    void couponPercentApplies() {
        Coupon save10 = new Coupon("SAVE10", CouponKind.PERCENT, new BigDecimal("10"));
        Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, "save10", List.of(),
                siteWithServiceCharge("0"), save10);
        assertMoney("45.00", q.discount());
        assertEquals("Coupon SAVE10", q.discountLabel());
        assertMoney("405.00", q.total());
    }

    @Test
    void couponFixedCappedAtSubtotal() {
        Coupon mega = new Coupon("MEGA", CouponKind.FIXED, new BigDecimal("100000"));
        Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, "MEGA", List.of(),
                siteWithServiceCharge("0"), mega);
        assertMoney("450", q.discount());
        assertEquals(0, q.subtotal().compareTo(q.discount()));
        assertMoney("0.00", q.total());
    }

    @Test
    void invalidCouponsSurfaceReasonButNeverBlock() {
        Coupon expired = new Coupon("EXPIRED", CouponKind.PERCENT, new BigDecimal("10"));
        expired.setExpiresOn(TODAY.minusDays(1));
        Coupon usedUp = new Coupon("USEDUP", CouponKind.PERCENT, new BigDecimal("10"));
        usedUp.setMaxUses(1);
        usedUp.setUses(1);
        Coupon bigOnly = new Coupon("BIGONLY", CouponKind.PERCENT, new BigDecimal("10"));
        bigOnly.setMinSubtotal(new BigDecimal("100000"));
        Coupon off = new Coupon("OFF", CouponKind.PERCENT, new BigDecimal("10"));
        off.setActive(false);

        record Case(String code, String phrase) {
        }
        List<Case> cases = List.of(
                new Case("EXPIRED", "expired"),
                new Case("USEDUP", "used up"),
                new Case("BIGONLY", "at least"),
                new Case("OFF", "no longer active"),
                new Case("NOSUCH", "exist"));
        for (Case c : cases) {
            Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, c.code(), List.of(),
                    siteWithServiceCharge("0"), expired, usedUp, bigOnly, off);
            assertTrue(q.couponError() != null && q.couponError().contains(c.phrase()),
                    () -> c.code() + " -> " + q.couponError());
            assertMoney("0", q.discount());
            assertNull(q.coupon(), c.code());
        }
    }

    @Test
    void volumeDiscountBeatsSmallerCouponBestOneWins() {
        VolumeDiscount vol = new VolumeDiscount(7, new BigDecimal("20"));
        Coupon small = new Coupon("SMALL", CouponKind.PERCENT, new BigDecimal("5"));
        // 7 printed pages -> volume 20% (90) beats coupon 5% (22.5)
        Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, "SMALL", List.of(vol),
                siteWithServiceCharge("0"), small);
        assertMoney("90.00", q.discount());
        assertTrue(q.discountLabel().contains("Bulk discount"), q.discountLabel());
        assertNull(q.coupon()); // coupon not consumed when volume wins
    }

    @Test
    void couponBeatsSmallerVolumeDiscount() {
        VolumeDiscount vol = new VolumeDiscount(7, new BigDecimal("5"));
        Coupon big = new Coupon("BIG", CouponKind.PERCENT, new BigDecimal("50"));
        Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, "BIG", List.of(vol),
                siteWithServiceCharge("0"), big);
        assertEquals("Coupon BIG", q.discountLabel());
        assertMoney("225.00", q.discount());
    }

    @Test
    void serviceChargeOnDiscountedSubtotal() {
        Coupon half = new Coupon("HALF", CouponKind.PERCENT, new BigDecimal("50"));
        Quote q = quote(optionsJobs(), Fulfillment.PICKUP, null, "HALF", List.of(),
                siteWithServiceCharge("10"), half);
        // 450 - 225 = 225, service 10% = 22.50, total 247.50
        assertMoney("22.50", q.serviceFee());
        assertMoney("247.50", q.total());
    }

    @Test
    void jobPriceMixedNoColourPagesIsAllBw() {
        JobSpec allBw = new JobSpec(4, Color.MIXED, PaperSize.A4, Sides.SINGLE, 1, List.of());
        assertMoney("200", engine.jobPrice(allBw, starterRates())); // 4 × 50
    }

    @Test
    void toKoboMatchesDjangoIntConversion() {
        assertEquals(10000L, engine.toKobo(new BigDecimal("100.00")));
        assertEquals(45000L, engine.toKobo(new BigDecimal("450")));
    }
}
