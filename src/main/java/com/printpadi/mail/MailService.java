package com.printpadi.mail;

import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.Order;
import com.printpadi.domain.PrintJob;
import com.printpadi.domain.SiteSetting;
import com.printpadi.domain.SiteSettingsLoader;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Composes the customer/owner order emails verbatim from Django's
 * {@code printing/emails.py} and hands them to {@link AsyncMailSender} for
 * fire-and-forget delivery. Bodies are rendered here (with the order still
 * managed) so the async thread never touches JPA.
 */
@Stateless
public class MailService {

    @Inject
    private AsyncMailSender sender;

    @Inject
    private SiteSettingsLoader siteSettings;

    /** Port of emails.send_order_confirmed: receipt to the customer + alert to the owner. */
    public void sendOrderConfirmed(Order order) {
        SiteSetting site = siteSettings.load();
        String jobs = jobsSummary(order);
        String fulfillment = fulfillmentLine(order);
        String breakdown = breakdown(order);

        sender.deliver(
                "Order " + order.getReference() + " confirmed — " + site.getBusinessName(),
                "Hi " + order.getCustomerName() + ",\n\n"
                        + "We've received your payment of ₦" + plain(order.getTotal())
                        + ". Your print order:\n\n" + jobs + "\n\n"
                        + breakdown + "\n\n"
                        + fulfillment + "\n\n"
                        + "Track your order anytime with reference " + order.getReference()
                        + " and your phone number.\n\n"
                        + "Your files are automatically deleted 24 hours after your order completes.\n\n"
                        + "— " + site.getBusinessName(),
                List.of(order.getCustomerEmail()));

        sender.deliver(
                "NEW ORDER " + order.getReference() + " — ₦" + plain(order.getTotal()),
                order.getCustomerName() + " (" + order.getCustomerPhone() + ") paid ₦"
                        + plain(order.getTotal()) + ".\n"
                        + fulfillment + "\n\nFiles:\n" + jobs
                        + "\n\nOpen the admin to download the files.",
                List.of(site.getNotifyEmail()));
    }

    /** Port of emails.send_status_update. */
    public void sendStatusUpdate(Order order) {
        SiteSetting site = siteSettings.load();
        sender.deliver(
                "Order " + order.getReference() + ": " + order.getStatus().getLabel()
                        + " — " + site.getBusinessName(),
                "Hi " + order.getCustomerName() + ",\n\n"
                        + "Your order " + order.getReference() + " is now: "
                        + order.getStatus().getLabel() + ".\n\n"
                        + "— " + site.getBusinessName(),
                List.of(order.getCustomerEmail()));
    }

    private static String jobsSummary(Order order) {
        return order.getJobs().stream()
                .map(MailService::jobLine)
                .collect(Collectors.joining("\n"));
    }

    private static String jobLine(PrintJob j) {
        return "  • " + j.getOriginalFilename() + " — " + j.getPageCount() + " page(s), "
                + j.getColorSummary() + ", " + j.getPaperSize().getLabel() + ", "
                + j.getSides().getLabel() + ", " + j.getCopies() + " cop(ies)";
    }

    private static String fulfillmentLine(Order order) {
        if (order.getFulfillment() == Fulfillment.DELIVERY) {
            return "Delivery (" + order.getZoneName() + ") to: " + order.getDeliveryAddress();
        }
        String where = order.getPickupDetails() == null || order.getPickupDetails().isBlank()
                ? "our shop" : order.getPickupDetails();
        return "Pickup at " + where;
    }

    private static String breakdown(Order order) {
        StringBuilder b = new StringBuilder("Printing: ₦").append(plain(order.getSubtotal()));
        if (order.getDiscountAmount() != null && order.getDiscountAmount().signum() != 0) {
            b.append("\n").append(order.getDiscountLabel()).append(": −₦")
                    .append(plain(order.getDiscountAmount()));
        }
        if (order.getServiceFee() != null && order.getServiceFee().signum() != 0) {
            b.append("\nService charge: ₦").append(plain(order.getServiceFee()));
        }
        b.append("\nDelivery: ₦").append(plain(order.getDeliveryFee()));
        b.append("\nTotal paid: ₦").append(plain(order.getTotal()));
        return b.toString();
    }

    private static String plain(java.math.BigDecimal v) {
        return v == null ? "0" : v.toPlainString();
    }
}
