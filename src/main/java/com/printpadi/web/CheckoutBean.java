package com.printpadi.web;

import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.PickupLocation;
import com.printpadi.domain.SiteSettingsLoader;
import com.printpadi.pricing.JobSpec;
import com.printpadi.pricing.NoRateConfiguredException;
import com.printpadi.pricing.PricingService;
import com.printpadi.pricing.Quote;

import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Step 3 backing bean — port of {@code printing.views.checkout} +
 * {@code printing.forms.CheckoutForm}: fulfillment choice, customer details,
 * coupon, server-side breakdown, and transactional order creation.
 */
@Named("checkoutBean")
@ViewScoped
public class CheckoutBean implements Serializable {

    /** forms.CheckoutForm.clean_customer_phone's regex. */
    private static final Pattern PHONE = Pattern.compile("\\+?\\d[\\d\\s-]{8,}");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Inject
    private DraftStore draftStore;

    @Inject
    private OrderFlowService orders;

    @Inject
    private PricingService pricing;

    @Inject
    private SiteSettingsLoader siteSettings;

    private final Map<String, String> values = new LinkedHashMap<>();
    private final Map<String, String> errors = new HashMap<>();

    private transient List<JobSpec> jobs;
    private transient Quote quote;
    private transient List<DeliveryZone> zones;
    private transient List<PickupLocation> pickups;

    @PostConstruct
    void defaults() {
        values.put("fulfillment", Fulfillment.PICKUP.getValue());
    }

    /** viewAction: orders-open + session guards, then the initial breakdown. */
    public void begin() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (!siteSettings.load().isOrdersOpen()) {
            Pages.render(fc, "/print/orders_closed");
            return;
        }
        if (resolveJobs() == null) {
            Pages.info(fc, "Let's set up your print job first.");
            Pages.redirect(fc, "/print/upload.xhtml");
            return;
        }
        try {
            quote = computeQuote();
        } catch (NoRateConfiguredException e) {
            Pages.error(fc, "That option isn't available right now.");
            Pages.redirect(fc, "/print/options.xhtml");
        }
    }

    /** Port of views._checkout_jobs: jobs re-parsed from the session, or null. */
    private List<JobSpec> resolveJobs() {
        if (jobs != null) {
            return jobs;
        }
        if (draftStore.isEmpty() || !draftStore.hasSavedOptions()) {
            return null;
        }
        try {
            jobs = OptionParser.parse(draftStore.getSavedOptions(), draftStore.getDrafts());
        } catch (OptionValidationException e) {
            return null;
        }
        return jobs;
    }

    /** Port of views._breakdown: quote from the current form values. */
    private Quote computeQuote() {
        Fulfillment fulfillment = fulfillmentOrDefault(values.get("fulfillment"));
        DeliveryZone zone = orders.findZone(parseId(values.get("zone")));
        PickupLocation pickup = orders.findPickup(parseId(values.get("pickup")));
        return pricing.quote(jobs, fulfillment, zone, pickup, value("coupon_code"));
    }

    public String submit() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (!siteSettings.load().isOrdersOpen()) {
            Pages.render(fc, "/print/orders_closed");
            return null;
        }
        if (resolveJobs() == null) {
            Pages.info(fc, "Let's set up your print job first.");
            Pages.redirect(fc, "/print/upload.xhtml");
            return null;
        }
        readSubmittedValues(fc);
        validate();
        try {
            quote = computeQuote();
        } catch (NoRateConfiguredException e) {
            Pages.error(fc, "That option isn't available right now.");
            Pages.redirect(fc, "/print/options.xhtml");
            return null;
        }
        if (!value("coupon_code").isEmpty() && quote.couponError() != null) {
            errors.put("coupon_code", quote.couponError());
        }
        if (!errors.isEmpty()) {
            return null;
        }

        CheckoutData form = new CheckoutData();
        form.setCustomerName(value("customer_name"));
        form.setCustomerPhone(value("customer_phone"));
        form.setCustomerEmail(value("customer_email"));
        form.setFulfillment(fulfillmentOrDefault(values.get("fulfillment")));
        form.setZoneId(parseId(values.get("zone")));
        form.setPickupId(parseId(values.get("pickup")));
        form.setDeliveryAddress(value("delivery_address"));
        form.setCouponCode(value("coupon_code"));

        String reference = orders.createOrder(draftStore.getDrafts(), jobs, form, quote);
        draftStore.clearDrafts();
        Pages.redirect(fc, "/print/pay.xhtml?reference=" + Pages.urlEncode(reference));
        return null;
    }

    private void readSubmittedValues(FacesContext fc) {
        Map<String, String> params = fc.getExternalContext().getRequestParameterMap();
        for (String field : List.of("customer_name", "customer_phone", "customer_email",
                "fulfillment", "zone", "pickup", "delivery_address", "coupon_code")) {
            values.put(field, params.getOrDefault(field, ""));
        }
    }

    /** Port of CheckoutForm.clean_* + clean with the exact Django messages. */
    private void validate() {
        errors.clear();
        if (value("customer_name").isEmpty()) {
            errors.put("customer_name", "This field is required.");
        }
        String phone = value("customer_phone");
        values.put("customer_phone", phone);
        if (phone.isEmpty()) {
            errors.put("customer_phone", "This field is required.");
        } else if (!PHONE.matcher(phone).matches()) {
            errors.put("customer_phone", "Enter a valid phone number, e.g. 08012345678.");
        }
        String email = value("customer_email");
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) {
            errors.put("customer_email", "Enter a valid email address.");
        }
        Fulfillment fulfillment = fulfillmentOrDefault(values.get("fulfillment"));
        if (fulfillment == Fulfillment.DELIVERY) {
            if (orders.findZone(parseId(values.get("zone"))) == null) {
                errors.put("zone", "Choose a delivery area.");
            }
            if (value("delivery_address").isEmpty()) {
                errors.put("delivery_address", "Please tell us where to deliver.");
            }
        } else {
            if (!getPickups().isEmpty() && orders.findPickup(parseId(values.get("pickup"))) == null) {
                errors.put("pickup", "Choose a pickup location.");
            }
        }
    }

    private String value(String field) {
        String v = values.get(field);
        return v == null ? "" : v.strip();
    }

    private static Fulfillment fulfillmentOrDefault(String raw) {
        for (Fulfillment f : Fulfillment.values()) {
            if (f.getValue().equals(raw)) {
                return f;
            }
        }
        return Fulfillment.PICKUP;
    }

    private static Long parseId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // --- View accessors ---------------------------------------------------

    public Map<String, String> getValues() {
        return values;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    public Quote getQuote() {
        return quote;
    }

    public boolean isHasDiscount() {
        return quote != null && quote.discount() != null && quote.discount().signum() != 0;
    }

    public boolean isHasServiceFee() {
        return quote != null && quote.serviceFee() != null && quote.serviceFee().signum() != 0;
    }

    public List<Draft> getDrafts() {
        return draftStore.getDrafts();
    }

    public Fulfillment[] getFulfillments() {
        return Fulfillment.values();
    }

    public List<DeliveryZone> getZones() {
        if (zones == null) {
            zones = orders.activeZones();
        }
        return zones;
    }

    public List<PickupLocation> getPickups() {
        if (pickups == null) {
            pickups = orders.activePickups();
        }
        return pickups;
    }

    public boolean pickupChecked(Long pickupId) {
        if (getPickups().size() == 1) {
            return true;
        }
        Long selected = parseId(values.get("pickup"));
        return selected != null && selected.equals(pickupId);
    }

    public boolean fulfillmentChecked(String value) {
        String current = values.getOrDefault("fulfillment", Fulfillment.PICKUP.getValue());
        return current.equals(value);
    }

    public boolean zoneSelected(Long zoneId) {
        Long selected = parseId(values.get("zone"));
        return selected != null && selected.equals(zoneId);
    }
}
