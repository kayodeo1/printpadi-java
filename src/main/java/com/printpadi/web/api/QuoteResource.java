package com.printpadi.web.api;

import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.PickupLocation;
import com.printpadi.pricing.JobSpec;
import com.printpadi.pricing.NoRateConfiguredException;
import com.printpadi.pricing.PricingService;
import com.printpadi.pricing.Quote;
import com.printpadi.web.DraftStore;
import com.printpadi.web.OptionParser;
import com.printpadi.web.OptionValidationException;
import com.printpadi.web.OrderFlowService;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Live pricing endpoints called by the ported page JS — the JSON replacement for
 * Django's htmx views {@code printing.views.quote} and {@code printing.views.breakdown}.
 */
@Path("/print")
@RequestScoped
public class QuoteResource {

    @Inject
    private DraftStore draftStore;

    @Inject
    private PricingService pricing;

    @Inject
    private OrderFlowService orders;

    /** Options step: running printing cost while the customer tweaks options. */
    @POST
    @Path("/quote")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.APPLICATION_JSON)
    public Response quote(MultivaluedMap<String, String> form) {
        if (draftStore.isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("No files uploaded.").type(MediaType.TEXT_PLAIN).build();
        }
        try {
            var jobs = OptionParser.parse(firstValues(form), draftStore.getDrafts());
            Quote result = pricing.quote(jobs, Fulfillment.PICKUP, null, null, "");
            return Response.ok(QuoteJson.quote(result)).build();
        } catch (OptionValidationException | NoRateConfiguredException e) {
            return Response.ok(QuoteJson.error(e.getMessage())).build();
        }
    }

    /** Checkout step: re-quote as the fulfillment/zone/coupon inputs change. */
    @POST
    @Path("/breakdown")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.APPLICATION_JSON)
    public Response breakdown(MultivaluedMap<String, String> form) {
        if (draftStore.isEmpty() || !draftStore.hasSavedOptions()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Session expired.").type(MediaType.TEXT_PLAIN).build();
        }
        java.util.List<JobSpec> jobs;
        try {
            jobs = OptionParser.parse(draftStore.getSavedOptions(), draftStore.getDrafts());
        } catch (OptionValidationException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Session expired.").type(MediaType.TEXT_PLAIN).build();
        }
        Fulfillment fulfillment = fulfillmentOrDefault(form.getFirst("fulfillment"));
        DeliveryZone zone = orders.findZone(parseId(form.getFirst("zone")));
        PickupLocation pickup = orders.findPickup(parseId(form.getFirst("pickup")));
        String couponCode = form.getFirst("coupon_code");
        try {
            Quote result = pricing.quote(jobs, fulfillment, zone, pickup,
                    couponCode == null ? "" : couponCode);
            return Response.ok(QuoteJson.quote(result)).build();
        } catch (NoRateConfiguredException e) {
            return Response.ok(QuoteJson.error(e.getMessage())).build();
        }
    }

    private static Map<String, String> firstValues(MultivaluedMap<String, String> form) {
        Map<String, String> params = new LinkedHashMap<>();
        form.forEach((k, v) -> {
            if (!v.isEmpty()) {
                params.put(k, v.get(0));
            }
        });
        return params;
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
}
