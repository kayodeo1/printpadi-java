package com.printpadi.config;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import com.printpadi.domain.PrintJob;
import com.printpadi.storage.FileStorage;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Honours the "customer files are deleted 24h after the order is completed or
 * cancelled" privacy promise.
 *
 * <p>The Django app had no cron on Render's free tier, so it piggybacked the
 * sweep on the {@code /healthz} uptime ping behind an hourly cache lock. On a
 * real container we use a proper EJB timer instead — same query, same 24h
 * window, same 50-row batch — so correctness no longer depends on an external
 * pinger.
 */
@Singleton
@Startup
public class FilePurgeTimer {

    private static final Logger LOG = Logger.getLogger(FilePurgeTimer.class.getName());
    private static final int BATCH = 50;

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    @Inject
    private FileStorage storage;

    /** Runs at the top of every hour, matching the Django once-an-hour cadence. */
    @Schedule(hour = "*", minute = "0", second = "0", persistent = false)
    public void sweep() {
        try {
            purgeCompletedOrderFiles();
        } catch (RuntimeException e) {
            // Never let a sweep failure escape the timer thread.
            LOG.log(Level.WARNING, "File purge sweep failed", e);
        }
    }

    void purgeCompletedOrderFiles() {
        Instant cutoff = Instant.now().minus(24, ChronoUnit.HOURS);
        List<Order> stale = em.createQuery(
                        "select o from Order o "
                                + "where o.status in :statuses "
                                + "and o.completedAt < :cutoff "
                                + "and o.filesPurged = false "
                                + "order by o.completedAt asc", Order.class)
                .setParameter("statuses", List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED))
                .setParameter("cutoff", cutoff)
                .setMaxResults(BATCH)
                .getResultList();

        for (Order order : stale) {
            for (PrintJob job : order.getJobs()) {
                String key = job.getFile();
                if (key != null && !key.isBlank()) {
                    try {
                        storage.delete(key);
                    } catch (RuntimeException e) {
                        // Best effort: still mark the order purged so we don't loop on it.
                        LOG.log(Level.FINE, () -> "Could not delete file " + key + " for order " + order.getReference());
                    }
                    job.setFile(null);
                }
            }
            order.setFilesPurged(true);
        }
        if (!stale.isEmpty()) {
            LOG.info("Purged files for " + stale.size() + " completed/cancelled order(s).");
        }
    }
}
