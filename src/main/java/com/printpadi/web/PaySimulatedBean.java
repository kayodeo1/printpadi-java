package com.printpadi.web;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import com.printpadi.payment.PaymentService;
import com.printpadi.payment.PaystackClient;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;

/**
 * Dev-only simulated payment — the no-Paystack-keys + DEBUG branch of
 * {@code printing.views.pay}. Refuses to run when real keys are configured, exactly
 * like Django (the simulated branch is unreachable once is_configured() is true).
 */
@Named("paySimulatedBean")
@ViewScoped
public class PaySimulatedBean implements Serializable {

    @Inject
    private transient PaymentService paymentService;

    @Inject
    private transient PaystackClient client;

    private String reference;
    private transient Order order;

    public void begin() {
        FacesContext fc = FacesContext.getCurrentInstance();
        order = paymentService.findByReference(reference == null ? "" : reference);
        if (order == null) {
            Pages.notFound(fc);
            return;
        }
        // Never a simulated path in prod or once keys exist: let pay decide again.
        if (client.isConfigured() || !WebEnv.isDebug(fc)
                || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            Pages.redirect(fc, "/print/pay.xhtml?reference=" + Pages.urlEncode(reference));
        }
    }

    public String simulatePay() {
        FacesContext fc = FacesContext.getCurrentInstance();
        Order current = paymentService.findByReference(reference == null ? "" : reference);
        if (current == null) {
            Pages.notFound(fc);
            return null;
        }
        if (!client.isConfigured() && WebEnv.isDebug(fc)) {
            paymentService.markPaid(current.getId(), null, null, "{\"simulated\": true}");
        }
        Pages.redirect(fc, "/print/confirmation.xhtml?reference=" + Pages.urlEncode(reference));
        return null;
    }

    public Order getOrder() {
        if (order == null && reference != null) {
            order = paymentService.findByReference(reference);
        }
        return order;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }
}
