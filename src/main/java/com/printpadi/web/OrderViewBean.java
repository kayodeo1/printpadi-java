package com.printpadi.web;

import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/**
 * Read-only order lookup by reference for the confirmation / payment_pending /
 * payment_error pages — port of Django's {@code get_object_or_404(Order, reference=…)}.
 */
@Named("orderView")
@RequestScoped
public class OrderViewBean {

    @Inject
    private OrderFlowService orders;

    private String reference;
    private Order order;

    public void load() {
        order = orders.findWithJobs(reference == null ? "" : reference);
        if (order == null) {
            Pages.notFound(FacesContext.getCurrentInstance());
        }
    }

    public Order getOrder() {
        return order;
    }

    public boolean isPendingPayment() {
        return order != null && order.getStatus() == OrderStatus.PENDING_PAYMENT;
    }

    public boolean isDelivery() {
        return order != null && order.getFulfillment() == Fulfillment.DELIVERY;
    }

    public boolean isHasDiscount() {
        return order != null && order.getDiscountAmount() != null
                && order.getDiscountAmount().signum() != 0;
    }

    public boolean isHasServiceFee() {
        return order != null && order.getServiceFee() != null
                && order.getServiceFee().signum() != 0;
    }

    public String getPickupDetailsOrShop() {
        if (order == null || order.getPickupDetails() == null
                || order.getPickupDetails().isBlank()) {
            return "our shop";
        }
        return order.getPickupDetails();
    }

    /** Prefilled track link: ?reference=REF&phone=… with the phone URL-encoded. */
    public String getTrackUrl() {
        if (order == null) {
            return "";
        }
        FacesContext fc = FacesContext.getCurrentInstance();
        return fc.getExternalContext().getRequestContextPath()
                + "/print/track.xhtml?reference=" + Pages.urlEncode(order.getReference())
                + "&phone=" + Pages.urlEncode(order.getCustomerPhone());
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
}
