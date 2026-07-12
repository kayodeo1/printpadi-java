package com.printpadi.dashboard;

import com.printpadi.domain.Coupon;
import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.PickupLocation;
import com.printpadi.domain.PricingRate;
import com.printpadi.domain.SiteSetting;
import com.printpadi.domain.SiteSettingsLoader;
import com.printpadi.domain.VolumeDiscount;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

/** CRUD helpers for dashboard formset-style editors. */
@Stateless
public class DashboardRepository {

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    @Inject
    private SiteSettingsLoader siteSettingsLoader;

    public SiteSetting loadSettings() {
        return siteSettingsLoader.load();
    }

    public SiteSetting saveSettings(SiteSetting setting) {
        // SiteSettingsLoader.save already invalidates the cache
        return siteSettingsLoader.save(setting);
    }

    public List<PricingRate> allRates() {
        return em.createQuery("SELECT r FROM PricingRate r ORDER BY r.id", PricingRate.class)
                .getResultList();
    }

    public PricingRate mergeRate(PricingRate rate) {
        return em.merge(rate);
    }

    public List<VolumeDiscount> allVolumes() {
        return em.createQuery("SELECT v FROM VolumeDiscount v ORDER BY v.minPages", VolumeDiscount.class)
                .getResultList();
    }

    public VolumeDiscount mergeVolume(VolumeDiscount v) {
        return em.merge(v);
    }

    public void persistVolume(VolumeDiscount v) {
        em.persist(v);
    }

    public void removeVolume(VolumeDiscount v) {
        VolumeDiscount managed = v.getId() == null ? v : em.find(VolumeDiscount.class, v.getId());
        if (managed != null) {
            em.remove(managed);
        }
    }

    public List<Coupon> allCoupons() {
        return em.createQuery("SELECT c FROM Coupon c ORDER BY c.id DESC", Coupon.class).getResultList();
    }

    public Coupon mergeCoupon(Coupon c) {
        return em.merge(c);
    }

    public void persistCoupon(Coupon c) {
        em.persist(c);
    }

    public List<DeliveryZone> allZones() {
        return em.createQuery("SELECT z FROM DeliveryZone z ORDER BY z.id", DeliveryZone.class)
                .getResultList();
    }

    public DeliveryZone mergeZone(DeliveryZone z) {
        return em.merge(z);
    }

    public void persistZone(DeliveryZone z) {
        em.persist(z);
    }

    public List<PickupLocation> allPickups() {
        return em.createQuery("SELECT p FROM PickupLocation p ORDER BY p.id", PickupLocation.class)
                .getResultList();
    }

    public PickupLocation mergePickup(PickupLocation p) {
        return em.merge(p);
    }

    public void persistPickup(PickupLocation p) {
        em.persist(p);
    }
}
