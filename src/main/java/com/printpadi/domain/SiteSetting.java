package com.printpadi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Port of core.models.SiteSetting — a single-row, admin-editable configuration.
 * The row is pinned to id=1 (Django uses {@code get_or_create(pk=1)}); the cached
 * 5-minute loader lives in {@link SiteSettingsLoader}.
 *
 * <p>Django has no created/updated timestamps on this model, so none are added here.
 */
@Entity
@Table(name = "site_setting")
public class SiteSetting {

    @Id
    private Long id;

    @Column(nullable = false, length = 100)
    private String businessName = "PrintPadi";

    /** Added to every order as a % of the (discounted) printing cost. 0 = none. */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal serviceChargePercent = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);

    @Column(length = 20)
    private String contactPhone = "";

    /** Where to send new-order notifications (owner's own email). */
    @Column
    private String notifyEmail = "";

    /** Untick to pause new orders (printer down, out of stock). */
    @Column(nullable = false)
    private boolean ordersOpen = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public BigDecimal getServiceChargePercent() {
        return serviceChargePercent;
    }

    public void setServiceChargePercent(BigDecimal serviceChargePercent) {
        this.serviceChargePercent = serviceChargePercent;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getNotifyEmail() {
        return notifyEmail;
    }

    public void setNotifyEmail(String notifyEmail) {
        this.notifyEmail = notifyEmail;
    }

    public boolean isOrdersOpen() {
        return ordersOpen;
    }

    public void setOrdersOpen(boolean ordersOpen) {
        this.ordersOpen = ordersOpen;
    }
}
