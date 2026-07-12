package com.printpadi.payment;

import com.printpadi.domain.Order;
import com.printpadi.domain.Payment;
import com.printpadi.domain.PaymentStatus;
import com.printpadi.mail.MailService;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Locale;

/**
 * Persistence + state-transition half of {@code printing/paystack.py}: reference
 * resolution, the get-or-create pending payment on checkout init, and the
 * idempotent {@code mark_paid} transition (underpayment rejection, coupon burn on
 * real payment only, confirmation email). Container-managed JTA transactions.
 */
@Stateless
public class PaymentService {

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    @Inject
    private PaystackClient client;

    @Inject
    private MailService mailService;

    /** Paystack requires an email; phone-only customers get a synthetic one. */
    public static String emailFor(String customerEmail, String reference) {
        if (customerEmail != null && !customerEmail.isBlank()) {
            return customerEmail;
        }
        return reference.toLowerCase(Locale.ROOT) + "@no-email.invalid";
    }

    public Order findByReference(String reference) {
        return em.createQuery("select o from Order o where o.reference = :ref", Order.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }

    /** Port of paystack.resolve_order: map an attempt-suffixed reference back to its order. */
    public Order resolveOrder(String paystackReference) {
        Payment payment = em.createQuery(
                        "select p from Payment p where p.paystackReference = :ref", Payment.class)
                .setParameter("ref", paystackReference)
                .getResultStream().findFirst().orElse(null);
        if (payment != null) {
            return payment.getOrder();
        }
        return findByReference(paystackReference);
    }

    /**
     * Port of paystack.initialize_transaction: create the Paystack transaction and
     * record a pending Payment (get-or-create), returning the checkout URL.
     */
    public String startCheckout(String reference, String callbackUrl) {
        Order order = findByReference(reference);
        if (order == null) {
            throw new PaystackException("Unknown order " + reference);
        }
        String psReference = order.nextPaymentReference();
        String email = emailFor(order.getCustomerEmail(), order.getReference());
        String authUrl = client.initializeTransaction(
                email, order.totalKobo(), psReference, callbackUrl,
                order.getCustomerName(), order.getCustomerPhone());
        if (findPayment(psReference) == null) {
            Payment payment = new Payment(order, psReference, order.getTotal());
            em.persist(payment);
        }
        return authUrl;
    }

    /**
     * Port of paystack.mark_paid. Idempotent: flips a pending order to paid exactly
     * once (rejecting underpaid confirmations), burns the coupon use, records the
     * successful Payment, and fires the confirmation email.
     *
     * @param paidKobo amount confirmed by Paystack in kobo, or null when absent
     * @return true if this call performed the transition
     */
    public boolean markPaid(Long orderId, Long paidKobo, String paystackReference, String rawPayload) {
        Order order = em.find(Order.class, orderId, LockModeType.PESSIMISTIC_WRITE);
        if (order == null || !order.markPaid(paidKobo)) {
            return false;
        }
        String payRef = paystackReference != null ? paystackReference : order.getReference();
        Payment payment = findPayment(payRef);
        if (payment == null) {
            payment = new Payment(order, payRef, order.getTotal());
            em.persist(payment);
        }
        payment.setOrder(order);
        payment.setAmount(order.getTotal());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setRawPayload(rawPayload);
        // MailService delivers asynchronously, so this never blocks the callback.
        mailService.sendOrderConfirmed(order);
        return true;
    }

    private Payment findPayment(String paystackReference) {
        List<Payment> found = em.createQuery(
                        "select p from Payment p where p.paystackReference = :ref", Payment.class)
                .setParameter("ref", paystackReference)
                .getResultList();
        return found.isEmpty() ? null : found.get(0);
    }
}
