package com.printpadi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Port of printing.models.Coupon. */
@Entity
@Table(name = "coupon")
public class Coupon {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO_DP = new BigDecimal("0.01");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Convert(converter = CouponKindConverter.class)
    @Column(name = "kind", nullable = false, length = 10)
    private CouponKind kind = CouponKind.PERCENT;

    /** Percent or ₦, depending on {@link #kind}. */
    // "value" is a reserved word in H2/standard SQL; map to a safe column name
    // (the Java property stays `value` so getters and EL bindings are unaffected).
    @Column(name = "discount_value", nullable = false, precision = 8, scale = 2)
    private BigDecimal value;

    /** Only valid when the printing cost is at least this much. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minSubtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);

    /** Blank = never expires. */
    @Column
    private LocalDate expiresOn;

    /** Null = unlimited. */
    @Column
    private Integer maxUses;

    @Column(nullable = false)
    private int uses = 0;

    @Column(nullable = false)
    private boolean active = true;

    public Coupon() {
    }

    public Coupon(String code, CouponKind kind, BigDecimal value) {
        this.code = code;
        this.kind = kind;
        this.value = value;
    }

    /** Port of Coupon.save(): normalise the code to trimmed upper-case. */
    @PrePersist
    @PreUpdate
    void normalizeCode() {
        if (code != null) {
            code = code.strip().toUpperCase();
        }
    }

    /**
     * Discount amount for this subtotal, or throws {@link CouponInvalidException}
     * with a customer-readable reason. Port of Coupon.discount_for.
     *
     * @param today the reference date for expiry (Django uses timezone.localdate()).
     */
    public BigDecimal discountFor(BigDecimal subtotal, LocalDate today) {
        if (!active) {
            throw new CouponInvalidException("That coupon is no longer active.");
        }
        if (expiresOn != null && today.isAfter(expiresOn)) {
            throw new CouponInvalidException("That coupon has expired.");
        }
        if (maxUses != null && uses >= maxUses) {
            throw new CouponInvalidException("That coupon has been fully used up.");
        }
        if (subtotal.compareTo(minSubtotal) < 0) {
            throw new CouponInvalidException(
                    "That coupon needs an order of at least ₦" + minSubtotal.toPlainString() + ".");
        }
        BigDecimal amount = kind == CouponKind.PERCENT
                ? subtotal.multiply(value).divide(HUNDRED)
                : value;
        return amount.min(subtotal).setScale(2, RoundingMode.HALF_EVEN);
    }

    public BigDecimal discountFor(BigDecimal subtotal) {
        return discountFor(subtotal, LocalDate.now());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public CouponKind getKind() {
        return kind;
    }

    public void setKind(CouponKind kind) {
        this.kind = kind;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public BigDecimal getMinSubtotal() {
        return minSubtotal;
    }

    public void setMinSubtotal(BigDecimal minSubtotal) {
        this.minSubtotal = minSubtotal;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    public Integer getMaxUses() {
        return maxUses;
    }

    public void setMaxUses(Integer maxUses) {
        this.maxUses = maxUses;
    }

    public int getUses() {
        return uses;
    }

    public void setUses(int uses) {
        this.uses = uses;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
