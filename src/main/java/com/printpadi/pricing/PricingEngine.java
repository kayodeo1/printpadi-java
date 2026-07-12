package com.printpadi.pricing;

import com.printpadi.domain.Color;
import com.printpadi.domain.Coupon;
import com.printpadi.domain.CouponInvalidException;
import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.PickupLocation;
import com.printpadi.domain.SiteSetting;
import com.printpadi.domain.VolumeDiscount;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stateless port of printing/pricing.py — the single source of truth for price
 * computation. The live quote, checkout breakdown and order creation all flow
 * through {@link #quote}, so the number the customer sees is the number charged.
 *
 * <p>All persistence is injected via {@link RateLookup} / {@link CouponLookup} and
 * plain lists, so this class is a pure function testable without a container.
 * All money is BigDecimal at scale 2 with HALF_EVEN rounding (Python Decimal's
 * default context rounding).
 */
public class PricingEngine {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    /** Django's Decimal quantize(TWO_DP) uses the context default, ROUND_HALF_EVEN. */
    private static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;

    /** Amount in kobo (NGN × 100) for Paystack, truncated like Django's int(). */
    public long toKobo(BigDecimal naira) {
        return naira.multiply(HUNDRED).setScale(0, RoundingMode.DOWN).longValueExact();
    }

    /**
     * Port of pricing.job_price. Mixed jobs pay the colour rate for the selected
     * pages and the B&W rate for the rest.
     */
    public BigDecimal jobPrice(JobSpec job, RateLookup rates) {
        BigDecimal perCopy;
        if (job.color() == Color.MIXED) {
            int nColor = job.colorPages().size();
            BigDecimal colorPart = rates.rateFor(Color.COLOR, job.paperSize(), job.sides())
                    .multiply(BigDecimal.valueOf(nColor));
            BigDecimal bwPart = rates.rateFor(Color.BW, job.paperSize(), job.sides())
                    .multiply(BigDecimal.valueOf((long) job.pageCount() - nColor));
            perCopy = colorPart.add(bwPart);
            return perCopy.multiply(BigDecimal.valueOf(job.copies()));
        }
        return rates.rateFor(job.color(), job.paperSize(), job.sides())
                .multiply(BigDecimal.valueOf(job.pageCount()))
                .multiply(BigDecimal.valueOf(job.copies()));
    }

    private record DiscountResult(BigDecimal amount, String label, Coupon coupon, String couponError) {
    }

    /**
     * Best-one-wins between the automatic volume discount and a coupon. An invalid
     * coupon never blocks checkout — the volume discount (if any) still applies and
     * the error message is surfaced. Port of pricing._best_discount.
     */
    private DiscountResult bestDiscount(List<JobSpec> jobs, BigDecimal subtotal, String couponCode,
                                        List<VolumeDiscount> volumeDiscounts, CouponLookup coupons,
                                        LocalDate today) {
        long totalPages = 0;
        for (JobSpec j : jobs) {
            totalPages += (long) j.pageCount() * j.copies();
        }
        final long pages = totalPages;
        VolumeDiscount volume = volumeDiscounts.stream()
                .filter(VolumeDiscount::isActive)
                .filter(v -> v.getMinPages() <= pages)
                .max(Comparator.comparingInt(VolumeDiscount::getMinPages))
                .orElse(null);
        BigDecimal volumeAmount = volume != null
                ? subtotal.multiply(volume.getPercent()).divide(HUNDRED).setScale(2, ROUNDING)
                : BigDecimal.ZERO;

        Coupon coupon = null;
        BigDecimal couponAmount = BigDecimal.ZERO;
        String couponError = null;
        String code = couponCode == null ? "" : couponCode.strip().toUpperCase();
        if (!code.isEmpty()) {
            coupon = coupons.byCode(code);
            if (coupon == null) {
                couponError = "That coupon code doesn't exist.";
            } else {
                try {
                    couponAmount = coupon.discountFor(subtotal, today);
                } catch (CouponInvalidException e) {
                    coupon = null;
                    couponError = e.getMessage();
                }
            }
        }

        if (coupon != null && couponAmount.compareTo(volumeAmount) >= 0) {
            return new DiscountResult(couponAmount, "Coupon " + coupon.getCode(), coupon, couponError);
        }
        if (volume != null && volumeAmount.compareTo(BigDecimal.ZERO) > 0) {
            String percent = volume.getPercent().stripTrailingZeros().toPlainString();
            return new DiscountResult(volumeAmount, "Bulk discount (" + percent + "% off)", null, couponError);
        }
        return new DiscountResult(BigDecimal.ZERO.setScale(2, ROUNDING), "", null, couponError);
    }

    /** Port of pricing.quote. */
    public Quote quote(List<JobSpec> jobs, Fulfillment fulfillment, DeliveryZone zone,
                       PickupLocation pickup, String couponCode, RateLookup rates,
                       List<VolumeDiscount> volumeDiscounts, CouponLookup coupons,
                       SiteSetting site, LocalDate today) {
        List<BigDecimal> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (JobSpec j : jobs) {
            BigDecimal line = jobPrice(j, rates);
            lines.add(line);
            subtotal = subtotal.add(line);
        }
        subtotal = subtotal.setScale(2, ROUNDING);

        DiscountResult best = bestDiscount(jobs, subtotal, couponCode, volumeDiscounts, coupons, today);
        BigDecimal discount = best.amount().setScale(2, ROUNDING);

        BigDecimal serviceFee;
        if (site.getServiceChargePercent().compareTo(BigDecimal.ZERO) != 0) {
            serviceFee = subtotal.subtract(discount)
                    .multiply(site.getServiceChargePercent())
                    .divide(HUNDRED)
                    .setScale(2, ROUNDING);
        } else {
            serviceFee = BigDecimal.ZERO.setScale(2, ROUNDING);
        }

        BigDecimal deliveryFee = BigDecimal.ZERO.setScale(2, ROUNDING);
        if (fulfillment == Fulfillment.DELIVERY && zone != null) {
            deliveryFee = zone.getFee().setScale(2, ROUNDING);
        }

        BigDecimal total = subtotal.subtract(discount).add(serviceFee).add(deliveryFee)
                .setScale(2, ROUNDING);

        return new Quote(lines, subtotal, discount, best.label(), best.coupon(),
                best.couponError(), serviceFee, deliveryFee, total);
    }
}
