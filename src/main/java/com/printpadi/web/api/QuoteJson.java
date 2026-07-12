package com.printpadi.web.api;

import com.printpadi.pricing.Quote;
import com.printpadi.web.MoneyFormat;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;

/**
 * JSON shape for the live pricing endpoints — the data the Django htmx partials
 * (_quote.html / _breakdown.html) rendered, now consumed by the ported JS via
 * fetch(). Amounts are decimal strings (never floats); {@code *Display} fields are
 * pre-formatted like {@code floatformat:"-2"|intcomma}.
 */
public final class QuoteJson {

    private static final MoneyFormat FMT = new MoneyFormat();

    private QuoteJson() {
    }

    /** {"error": "..."} — the htmx partials' error branch. */
    public static JsonObject error(String message) {
        return Json.createObjectBuilder().add("error", message).build();
    }

    /** {"quote": {...}} — subtotal/discount/fees/total plus coupon state. */
    public static JsonObject quote(Quote q) {
        JsonObjectBuilder quote = Json.createObjectBuilder()
                .add("subtotal", q.subtotal().toPlainString())
                .add("subtotalDisplay", FMT.naira(q.subtotal()))
                .add("discount", q.discount().toPlainString())
                .add("discountDisplay", FMT.naira(q.discount()))
                .add("discountLabel", q.discountLabel() == null ? "" : q.discountLabel())
                .add("serviceFee", q.serviceFee().toPlainString())
                .add("serviceFeeDisplay", FMT.naira(q.serviceFee()))
                .add("deliveryFee", q.deliveryFee().toPlainString())
                .add("deliveryFeeDisplay", FMT.naira(q.deliveryFee()))
                .add("total", q.total().toPlainString())
                .add("totalDisplay", FMT.naira(q.total()));
        if (q.couponError() != null) {
            quote.add("couponError", q.couponError());
        } else {
            quote.addNull("couponError");
        }
        if (q.coupon() != null) {
            quote.add("couponCode", q.coupon().getCode());
        } else {
            quote.addNull("couponCode");
        }
        return Json.createObjectBuilder().add("quote", quote).build();
    }
}
