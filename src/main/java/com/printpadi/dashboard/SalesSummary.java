package com.printpadi.dashboard;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure sales date math ported from {@code dashboard.views.queue} / {@code _sales}.
 * Today = local midnight; week = today start minus 6 days (last 7 calendar days).
 */
public final class SalesSummary {

    /** Money statuses: everything the customer has actually paid for. */
    public static final Set<OrderStatus> PAID_STATUSES = EnumSet.of(
            OrderStatus.PAID,
            OrderStatus.PRINTING,
            OrderStatus.READY_FOR_PICKUP,
            OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.COMPLETED);

    public static final Set<OrderStatus> ACTIVE_STATUSES = EnumSet.of(
            OrderStatus.PAID,
            OrderStatus.PRINTING,
            OrderStatus.READY_FOR_PICKUP,
            OrderStatus.OUT_FOR_DELIVERY);

    private SalesSummary() {
    }

    public static ZoneId zone() {
        // Django USE_TZ + Africa/Lagos in production; system default is fine for tests.
        String env = System.getenv("TZ");
        if (env != null && !env.isBlank()) {
            return ZoneId.of(env.trim());
        }
        return ZoneId.of("Africa/Lagos");
    }

    /** Local midnight of the day containing {@code now}. */
    public static Instant todayStart(Instant now, ZoneId zone) {
        LocalDate day = LocalDate.ofInstant(now, zone);
        return day.atStartOfDay(zone).toInstant();
    }

    /** Start of the rolling 7-day window (today and the previous 6 days). */
    public static Instant weekStart(Instant now, ZoneId zone) {
        return todayStart(now, zone).minusSeconds(6L * 24 * 60 * 60);
    }

    public static Totals totals(List<Order> paidOrders, Instant sinceInclusive) {
        int n = 0;
        BigDecimal naira = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
        if (paidOrders == null) {
            return new Totals(0, naira);
        }
        for (Order o : paidOrders) {
            if (o == null || o.getCreatedAt() == null) {
                continue;
            }
            if (sinceInclusive != null && o.getCreatedAt().isBefore(sinceInclusive)) {
                continue;
            }
            n++;
            if (o.getTotal() != null) {
                naira = naira.add(o.getTotal());
            }
        }
        return new Totals(n, naira);
    }

    public static final class Totals {
        private final int n;
        private final BigDecimal naira;

        public Totals(int n, BigDecimal naira) {
            this.n = n;
            this.naira = naira == null
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN)
                    : naira;
        }

        public int getN() {
            return n;
        }

        public BigDecimal getNaira() {
            return naira;
        }

        public String getNairaDisplay() {
            return MoneyFormat.naira(naira);
        }

        public String getOrdersLabel() {
            return n + " paid order" + (n == 1 ? "" : "s");
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Totals t)) {
                return false;
            }
            return n == t.n && naira.compareTo(t.naira) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(n, naira);
        }
    }
}
