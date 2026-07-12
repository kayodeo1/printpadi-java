package com.printpadi.web;

import com.printpadi.domain.Coupon;
import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.Fulfillment;
import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import com.printpadi.domain.PickupLocation;
import com.printpadi.domain.PricingRate;
import com.printpadi.domain.PrintJob;
import com.printpadi.pricing.JobSpec;
import com.printpadi.pricing.PricingService;
import com.printpadi.pricing.Quote;
import com.printpadi.storage.FileStorage;
import com.printpadi.storage.StorageKeys;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

/**
 * Web-flow persistence: catalog lookups for the pages, order tracking, and the
 * transactional order creation ported from {@code printing.views._create_order}.
 */
@Stateless
public class OrderFlowService {

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    @Inject
    private PricingService pricing;

    @Inject
    private FileStorage storage;

    /** Cheapest active per-page rate for the home hero — port of core.views.home. */
    public PricingRate cheapestRate() {
        return em.createQuery(
                        "select r from PricingRate r where r.active = true order by r.pricePerPage asc",
                        PricingRate.class)
                .setMaxResults(1)
                .getResultStream().findFirst().orElse(null);
    }

    public List<PickupLocation> activePickups() {
        // Django Meta ordering: ["name"]
        return em.createQuery(
                        "select p from PickupLocation p where p.active = true order by p.name",
                        PickupLocation.class)
                .getResultList();
    }

    public List<DeliveryZone> activeZones() {
        // Django Meta ordering: ["fee", "name"]
        return em.createQuery(
                        "select z from DeliveryZone z where z.active = true order by z.fee, z.name",
                        DeliveryZone.class)
                .getResultList();
    }

    /** Order with its jobs eagerly fetched, for page rendering after the EM closes. */
    public Order findWithJobs(String reference) {
        return em.createQuery(
                        "select distinct o from Order o left join fetch o.jobs "
                                + "where o.reference = :ref", Order.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }

    public DeliveryZone findZone(Long id) {
        return id == null ? null : em.find(DeliveryZone.class, id);
    }

    public PickupLocation findPickup(Long id) {
        return id == null ? null : em.find(PickupLocation.class, id);
    }

    /**
     * Port of the track() lookup: exact reference and a phone whose last 10 digits
     * match the stored number.
     */
    public Order trackOrder(String reference, String phone) {
        String suffix = phone.length() > 10 ? phone.substring(phone.length() - 10) : phone;
        return em.createQuery(
                        "select distinct o from Order o left join fetch o.jobs "
                                + "where o.reference = :ref "
                                + "and o.customerPhone like concat('%', :suffix)", Order.class)
                .setParameter("ref", reference)
                .setParameter("suffix", suffix)
                .getResultStream().findFirst().orElse(null);
    }

    /**
     * Port of _create_order: persist the order and its jobs, copying each draft's
     * bytes into the durable {@code orders/<reference>/<name>} layout and pricing
     * every line server-side. Returns the created order's reference.
     */
    public String createOrder(List<Draft> drafts, List<JobSpec> jobs, CheckoutData form, Quote quote) {
        Fulfillment fulfillment = form.getFulfillment();
        DeliveryZone zone = findZone(form.getZoneId());
        PickupLocation pickup = findPickup(form.getPickupId());

        Order order = new Order();
        order.setReference(Order.makeReference());
        order.setCustomerName(form.getCustomerName());
        order.setCustomerPhone(form.getCustomerPhone());
        order.setCustomerEmail(form.getCustomerEmail());
        order.setFulfillment(fulfillment);
        order.setDeliveryAddress(form.getDeliveryAddress());
        order.setZoneName(fulfillment == Fulfillment.DELIVERY && zone != null ? zone.getName() : "");
        order.setPickupDetails(
                fulfillment == Fulfillment.PICKUP && pickup != null ? pickup.getDetails() : "");
        order.setSubtotal(quote.subtotal());
        order.setDiscountAmount(quote.discount());
        order.setDiscountLabel(quote.discountLabel());
        order.setCoupon(quote.coupon() == null ? null : em.find(Coupon.class, quote.coupon().getId()));
        order.setServiceFee(quote.serviceFee());
        order.setDeliveryFee(quote.deliveryFee());
        order.setTotal(quote.total());
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        for (int i = 0; i < drafts.size(); i++) {
            Draft draft = drafts.get(i);
            JobSpec spec = jobs.get(i);
            byte[] bytes = storage.read(draft.getKey());
            String key = StorageKeys.jobKey(order.getReference(), draft.getName(), draft.getExt());
            storage.saveAt(key, bytes);

            PrintJob job = new PrintJob();
            job.setFile(key);
            job.setOriginalFilename(draft.getName());
            job.setPageCount(spec.pageCount());
            job.setColor(spec.color());
            job.setPaperSize(spec.paperSize());
            job.setSides(spec.sides());
            job.setCopies(spec.copies());
            job.setColorPages(spec.colorPages());
            job.setLinePrice(pricing.jobPrice(spec));
            order.addJob(job);
        }

        em.persist(order);
        return order.getReference();
    }
}
