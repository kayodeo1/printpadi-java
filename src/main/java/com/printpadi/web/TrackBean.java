package com.printpadi.web;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.util.Locale;

/**
 * Port of {@code printing.views.track}: lookup by reference (upper-cased) and the
 * last 10 digits of the phone number used for the order.
 */
@Named("trackBean")
@RequestScoped
public class TrackBean {

    @Inject
    private OrderFlowService orders;

    private String reference = "";
    private String phone = "";
    private boolean searched;
    private Order order;

    public void search() {
        reference = reference == null ? "" : reference.strip().toUpperCase(Locale.ROOT);
        phone = phone == null ? "" : phone.strip();
        if (!reference.isEmpty() && !phone.isEmpty()) {
            searched = true;
            order = orders.trackOrder(reference, phone);
        }
    }

    public boolean isSearched() {
        return searched;
    }

    public Order getOrder() {
        return order;
    }

    public boolean isPendingPayment() {
        return order != null && order.getStatus() == OrderStatus.PENDING_PAYMENT;
    }

    public String getPayUrl() {
        if (order == null) {
            return "";
        }
        FacesContext fc = FacesContext.getCurrentInstance();
        return fc.getExternalContext().getRequestContextPath()
                + "/print/pay.xhtml?reference=" + Pages.urlEncode(order.getReference());
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
