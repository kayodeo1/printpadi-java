package com.printpadi.web;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import com.printpadi.payment.PaymentService;
import com.printpadi.payment.PaystackClient;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Port of {@code printing.views.pay}: kick off a Paystack checkout for a pending
 * order, or fall back to the simulated payment (no keys + dev) / payment-error
 * pages, matching the Django branches 1:1.
 */
@Named("payBean")
@RequestScoped
public class PayBean {

    private static final Logger LOG = Logger.getLogger(PayBean.class.getName());

    @Inject
    private PaymentService paymentService;

    @Inject
    private PaystackClient client;

    private String reference;

    public void begin() {
        FacesContext fc = FacesContext.getCurrentInstance();
        Order order = paymentService.findByReference(reference == null ? "" : reference);
        if (order == null) {
            Pages.notFound(fc);
            return;
        }
        String encodedRef = Pages.urlEncode(order.getReference());
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            Pages.redirect(fc, "/print/confirmation.xhtml?reference=" + encodedRef);
            return;
        }

        if (client.isConfigured()) {
            try {
                String checkoutUrl = paymentService.startCheckout(
                        order.getReference(), callbackUrl(fc));
                Pages.redirectAbsolute(fc, checkoutUrl);
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, e,
                        () -> "Paystack initialize failed for " + order.getReference());
                Pages.redirect(fc, "/print/payment_error.xhtml?reference=" + encodedRef);
            }
            return;
        }

        // No Paystack keys (local dev): offer a simulated payment so the flow is testable.
        if (WebEnv.isDebug(fc)) {
            Pages.redirect(fc, "/print/pay_simulated.xhtml?reference=" + encodedRef);
            return;
        }
        Pages.redirect(fc, "/print/payment_error.xhtml?reference=" + encodedRef);
    }

    /** Absolute URL of the Paystack return page — Django's build_absolute_uri(callback). */
    private static String callbackUrl(FacesContext fc) {
        ExternalContext ec = fc.getExternalContext();
        jakarta.servlet.http.HttpServletRequest request =
                (jakarta.servlet.http.HttpServletRequest) ec.getRequest();
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equals(scheme) && port == 80)
                || ("https".equals(scheme) && port == 443);
        return scheme + "://" + host + (defaultPort ? "" : ":" + port)
                + request.getContextPath() + "/print/callback.xhtml";
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }
}
