package com.printpadi.dashboard;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import com.printpadi.domain.Payment;
import com.printpadi.domain.PrintJob;
import com.printpadi.storage.FileStorage;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/** Owner-dashboard order queries and destructive ops. */
@Stateless
public class OrderRepository {

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    @Inject
    private FileStorage fileStorage;

    public List<Order> findByStatuses(Collection<OrderStatus> statuses, int limit) {
        TypedQuery<Order> q = em.createQuery(
                "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.jobs WHERE o.status IN :st ORDER BY o.createdAt DESC",
                Order.class);
        q.setParameter("st", statuses);
        q.setMaxResults(limit);
        return q.getResultList();
    }

    public List<Order> findPaidSince(Instant since) {
        TypedQuery<Order> q = em.createQuery(
                "SELECT o FROM Order o WHERE o.status IN :st AND o.createdAt >= :since",
                Order.class);
        q.setParameter("st", SalesSummary.PAID_STATUSES);
        q.setParameter("since", since);
        return q.getResultList();
    }

    public Order findByReference(String reference) {
        List<Order> list = em.createQuery(
                        "SELECT o FROM Order o LEFT JOIN FETCH o.jobs LEFT JOIN FETCH o.payments WHERE o.reference = :ref",
                        Order.class)
                .setParameter("ref", reference)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public Order merge(Order order) {
        return em.merge(order);
    }

    /**
     * Permanently remove an order: best-effort file delete, payments, then record.
     * Port of {@code dashboard.views.delete_order}.
     */
    public void deleteFully(Order order) {
        Order managed = order.getId() != null ? em.find(Order.class, order.getId()) : order;
        if (managed == null) {
            return;
        }
        for (PrintJob job : managed.getJobs()) {
            if (job.getFile() != null && !job.getFile().isBlank() && fileStorage != null) {
                try {
                    fileStorage.delete(job.getFile());
                } catch (Exception ignored) {
                    // best-effort — still remove the DB record
                }
            }
        }
        for (Payment p : List.copyOf(managed.getPayments())) {
            em.remove(em.contains(p) ? p : em.merge(p));
        }
        managed.getPayments().clear();
        em.remove(managed);
    }
}
