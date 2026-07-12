package com.printpadi.web;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import com.printpadi.payment.PaymentService;
import com.printpadi.payment.PaystackClient;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.json.JsonObject;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Port of {@code printing.views.callback}: the customer returns from Paystack
 * checkout. Verify server-side — never trust the redirect itself.
 */
@Named("callbackBean")
@RequestScoped
public class CallbackBean {

    private static final Logger LOG = Logger.getLogger(CallbackBean.class.getName());

    @Inject
    private PaymentService paymentService;

    @Inject
    private PaystackClient client;

    private String reference = "";

    public void begin() {
        FacesContext fc = FacesContext.getCurrentInstance();
        String ref = reference == null ? "" : reference;
        Order order = paymentService.resolveOrder(ref);
        if (order == null) {
            Pages.notFound(fc);
            return;
        }
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT && client.isConfigured()) {
            JsonObject data = null;
            try {
                data = client.verifyTransaction(ref);
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, e, () -> "Paystack verify failed for " + ref);
            }
            if (data != null && "success".equals(data.getString("status", ""))) {
                Long kobo = data.containsKey("amount") && !data.isNull("amount")
                        ? data.getJsonNumber("amount").longValue() : null;
                paymentService.markPaid(order.getId(), kobo, ref, data.toString());
            }
            order = paymentService.resolveOrder(ref); // refresh_from_db
        }
        String encodedRef = Pages.urlEncode(order.getReference());
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            Pages.redirect(fc, "/print/payment_pending.xhtml?reference=" + encodedRef);
            return;
        }
        Pages.redirect(fc, "/print/confirmation.xhtml?reference=" + encodedRef);
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }
}
