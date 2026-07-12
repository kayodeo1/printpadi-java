package com.printpadi.dashboard;

import com.printpadi.domain.Coupon;
import com.printpadi.domain.CouponKind;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Port of dashboard coupons view. */
@Named("couponsBean")
@ViewScoped
public class CouponsBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private DashboardRepository repository;

    private List<Coupon> coupons = new ArrayList<>();
    private Coupon newCoupon = emptyCoupon();

    @PostConstruct
    void init() {
        reload();
    }

    private void reload() {
        coupons = new ArrayList<>(repository.allCoupons());
        newCoupon = emptyCoupon();
    }

    private static Coupon emptyCoupon() {
        Coupon c = new Coupon();
        c.setCode("");
        c.setKind(CouponKind.PERCENT);
        c.setValue(BigDecimal.ZERO);
        c.setMinSubtotal(BigDecimal.ZERO);
        c.setActive(true);
        return c;
    }

    public String save() {
        for (Coupon c : coupons) {
            repository.mergeCoupon(c);
        }
        if (newCoupon.getCode() != null && !newCoupon.getCode().isBlank()) {
            repository.persistCoupon(newCoupon);
        }
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Coupons saved.", null));
        return "/dashboard/coupons.xhtml?faces-redirect=true";
    }

    public String usesSummary() {
        return coupons.stream()
                .filter(c -> c.getId() != null)
                .map(c -> c.getCode() + " = " + c.getUses())
                .collect(Collectors.joining(", "));
    }

    public List<CouponKind> getKinds() {
        return Arrays.asList(CouponKind.values());
    }

    public List<Coupon> getCoupons() {
        return coupons;
    }

    public Coupon getNewCoupon() {
        return newCoupon;
    }

    public void setNewCoupon(Coupon newCoupon) {
        this.newCoupon = newCoupon;
    }
}
