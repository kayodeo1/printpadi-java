package com.printpadi.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Port of printing.models.Order, including its status-transition business logic. */
@Entity
@Table(name = "orders")
public class Order {

    /** printing.models.REFERENCE_ALPHABET — no 0/O, 1/I/L. */
    static final String REFERENCE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /** Port of printing.models.make_reference. */
    public static String makeReference() {
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(REFERENCE_ALPHABET.charAt(RANDOM.nextInt(REFERENCE_ALPHABET.length())));
        }
        return sb.toString();
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String reference;

    @Column(nullable = false, length = 100)
    private String customerName;

    @Column(nullable = false, length = 20)
    private String customerPhone;

    @Column
    private String customerEmail = "";

    @Convert(converter = FulfillmentConverter.class)
    @Column(name = "fulfillment", nullable = false, length = 10)
    private Fulfillment fulfillment;

    @Column(columnDefinition = "text")
    private String deliveryAddress = "";

    @Convert(converter = OrderStatusConverter.class)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(length = 80)
    private String zoneName = "";

    @Column(length = 300)
    private String pickupDetails = "";

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = zero();

    @Column(length = 80)
    private String discountLabel = "";

    @ManyToOne
    @JoinColumn(name = "coupon_id")
    private Coupon coupon;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal serviceFee = zero();

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal deliveryFee = zero();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column
    private Instant completedAt;

    @Column(nullable = false)
    private boolean filesPurged = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PrintJob> jobs = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<Payment> payments = new ArrayList<>();

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (reference == null) {
            reference = makeReference();
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    // --- Business logic --------------------------------------------------

    /**
     * Port of paystack.next_payment_reference: Paystack rejects duplicate
     * references, so every attempt gets a fresh one — the first uses the bare
     * order reference, later attempts are suffixed "-2", "-3", ...
     */
    public String nextPaymentReference() {
        int attempt = payments.size() + 1;
        return attempt == 1 ? reference : reference + "-" + attempt;
    }

    /** The order total expressed in kobo (NGN × 100), truncated like Django's int(). */
    public long totalKobo() {
        return total.multiply(HUNDRED).setScale(0, RoundingMode.DOWN).longValueExact();
    }

    /**
     * Port of the payment state transition in paystack.mark_paid. Idempotent:
     * flips a pending order to paid exactly once and burns the coupon use only
     * then. Returns true if this call performed the transition.
     *
     * @param paidKobo amount confirmed by Paystack in kobo, or null when no amount
     *                 was supplied. A confirmation for less than the order total is
     *                 rejected (partial charge / tampered replay / stale attempt).
     */
    public boolean markPaid(Long paidKobo) {
        if (status != OrderStatus.PENDING_PAYMENT) {
            return false;
        }
        if (paidKobo != null && paidKobo < totalKobo()) {
            return false;
        }
        status = OrderStatus.PAID;
        if (coupon != null) {
            // Uses are only burned on real payments, never on abandoned checkouts.
            coupon.setUses(coupon.getUses() + 1);
        }
        return true;
    }

    /**
     * Port of dashboard.set_status: moving to a terminal status starts the 24h
     * file-deletion clock; reopening a completed/cancelled order before its files
     * are purged stops the clock.
     */
    public void changeStatus(OrderStatus newStatus, Instant now) {
        if (newStatus == status) {
            return;
        }
        status = newStatus;
        if (newStatus == OrderStatus.COMPLETED || newStatus == OrderStatus.CANCELLED) {
            completedAt = now;
        } else if (completedAt != null && !filesPurged) {
            completedAt = null;
        }
    }

    /** Port of the whatsapp_number property: wa.me needs 234… not 080…. */
    @Transient
    public String getWhatsappNumber() {
        String digits = customerPhone == null ? "" : customerPhone.replaceAll("\\D", "");
        if (digits.startsWith("0") && digits.length() == 11) {
            digits = "234" + digits.substring(1);
        }
        return digits;
    }

    public void addJob(PrintJob job) {
        job.setOrder(this);
        jobs.add(job);
    }

    public void addPayment(Payment payment) {
        payment.setOrder(this);
        payments.add(payment);
    }

    // --- Getters / setters ----------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public Fulfillment getFulfillment() {
        return fulfillment;
    }

    public void setFulfillment(Fulfillment fulfillment) {
        this.fulfillment = fulfillment;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public String getZoneName() {
        return zoneName;
    }

    public void setZoneName(String zoneName) {
        this.zoneName = zoneName;
    }

    public String getPickupDetails() {
        return pickupDetails;
    }

    public void setPickupDetails(String pickupDetails) {
        this.pickupDetails = pickupDetails;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public String getDiscountLabel() {
        return discountLabel;
    }

    public void setDiscountLabel(String discountLabel) {
        this.discountLabel = discountLabel;
    }

    public Coupon getCoupon() {
        return coupon;
    }

    public void setCoupon(Coupon coupon) {
        this.coupon = coupon;
    }

    public BigDecimal getServiceFee() {
        return serviceFee;
    }

    public void setServiceFee(BigDecimal serviceFee) {
        this.serviceFee = serviceFee;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public void setDeliveryFee(BigDecimal deliveryFee) {
        this.deliveryFee = deliveryFee;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public boolean isFilesPurged() {
        return filesPurged;
    }

    public void setFilesPurged(boolean filesPurged) {
        this.filesPurged = filesPurged;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<PrintJob> getJobs() {
        return jobs;
    }

    public void setJobs(List<PrintJob> jobs) {
        this.jobs = jobs;
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public void setPayments(List<Payment> payments) {
        this.payments = payments;
    }
}
