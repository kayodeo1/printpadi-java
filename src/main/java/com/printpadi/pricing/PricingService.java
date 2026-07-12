package com.printpadi.pricing;

import com.printpadi.domain.Color;
import com.printpadi.domain.Coupon;
import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.PaperSize;
import com.printpadi.domain.PickupLocation;
import com.printpadi.domain.PricingRate;
import com.printpadi.domain.Sides;
import com.printpadi.domain.SiteSetting;
import com.printpadi.domain.SiteSettingsLoader;
import com.printpadi.domain.VolumeDiscount;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Container-managed façade over the stateless {@link PricingEngine}: pulls active
 * rates, volume discounts, the coupon and the cached site settings out of the
 * database and delegates the arithmetic. Port of the persistence side of
 * printing/pricing.py (rate_for, VolumeDiscount / Coupon queries, SiteSetting.load).
 */
@Stateless
public class PricingService {

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    @Inject
    private SiteSettingsLoader siteSettings;

    private final PricingEngine engine = new PricingEngine();

    public PricingEngine engine() {
        return engine;
    }

    /** Port of pricing.rate_for: active per-page price or {@link NoRateConfiguredException}. */
    public BigDecimal rateFor(Color color, PaperSize paperSize, Sides sides) {
        try {
            return em.createQuery(
                            "select r.pricePerPage from PricingRate r "
                                    + "where r.color = :color and r.paperSize = :paperSize "
                                    + "and r.sides = :sides and r.active = true", BigDecimal.class)
                    .setParameter("color", color)
                    .setParameter("paperSize", paperSize)
                    .setParameter("sides", sides)
                    .getSingleResult();
        } catch (NoResultException e) {
            throw new NoRateConfiguredException(
                    "No active price for " + paperSize.getValue() + "/" + color.getValue()
                            + "/" + sides.getValue());
        }
    }

    private RateLookup rateLookup() {
        return this::rateFor;
    }

    private List<VolumeDiscount> activeVolumeDiscounts() {
        return em.createQuery(
                        "select v from VolumeDiscount v where v.active = true order by v.minPages",
                        VolumeDiscount.class)
                .getResultList();
    }

    private CouponLookup couponLookup() {
        return code -> em.createQuery("select c from Coupon c where c.code = :code", Coupon.class)
                .setParameter("code", code)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);
    }

    public BigDecimal jobPrice(JobSpec job) {
        return engine.jobPrice(job, rateLookup());
    }

    public Quote quote(List<JobSpec> jobs, Fulfillment fulfillment, DeliveryZone zone,
                       PickupLocation pickup, String couponCode) {
        SiteSetting site = siteSettings.load();
        return engine.quote(jobs, fulfillment, zone, pickup, couponCode, rateLookup(),
                activeVolumeDiscounts(), couponLookup(), site, LocalDate.now());
    }
}
