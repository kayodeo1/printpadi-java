package com.printpadi.dashboard;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalesSummaryTest {

    private static final ZoneId LAGOS = ZoneId.of("Africa/Lagos");

    @Test
    void todayStartIsLocalMidnight() {
        // 2024-06-15 15:30 Lagos
        Instant now = LocalDate.of(2024, 6, 15).atTime(15, 30).atZone(LAGOS).toInstant();
        Instant start = SalesSummary.todayStart(now, LAGOS);
        assertEquals(
                LocalDate.of(2024, 6, 15).atStartOfDay(LAGOS).toInstant(),
                start);
    }

    @Test
    void weekStartIsSixDaysBeforeToday() {
        Instant now = LocalDate.of(2024, 6, 15).atTime(10, 0).atZone(LAGOS).toInstant();
        Instant week = SalesSummary.weekStart(now, LAGOS);
        Instant expected = LocalDate.of(2024, 6, 9).atStartOfDay(LAGOS).toInstant();
        assertEquals(expected, week);
    }

    @Test
    void totalsFiltersByCreatedAtAndSumsNaira() {
        Instant now = LocalDate.of(2024, 6, 15).atTime(12, 0).atZone(LAGOS).toInstant();
        Instant todayStart = SalesSummary.todayStart(now, LAGOS);

        Order today = order(todayStart.plusSeconds(3600), "100.00");
        Order yesterday = order(todayStart.minusSeconds(3600), "50.00");
        Order earlier = order(todayStart.minusSeconds(10 * 24 * 3600L), "999.00");

        SalesSummary.Totals t = SalesSummary.totals(List.of(today, yesterday, earlier), todayStart);
        assertEquals(1, t.getN());
        assertEquals(0, new BigDecimal("100.00").compareTo(t.getNaira()));

        Instant weekStart = SalesSummary.weekStart(now, LAGOS);
        SalesSummary.Totals w = SalesSummary.totals(List.of(today, yesterday, earlier), weekStart);
        assertEquals(2, w.getN());
        assertEquals(0, new BigDecimal("150.00").compareTo(w.getNaira()));
    }

    @Test
    void emptyListGivesZeros() {
        SalesSummary.Totals t = SalesSummary.totals(List.of(), Instant.now());
        assertEquals(0, t.getN());
        assertEquals(0, BigDecimal.ZERO.compareTo(t.getNaira()));
        assertEquals("0 paid orders", t.getOrdersLabel());
    }

    @Test
    void paidStatusesIncludeCompletedExcludePending() {
        assertTrue(SalesSummary.PAID_STATUSES.contains(OrderStatus.COMPLETED));
        assertTrue(SalesSummary.PAID_STATUSES.contains(OrderStatus.PAID));
        assertTrue(!SalesSummary.PAID_STATUSES.contains(OrderStatus.PENDING_PAYMENT));
        assertTrue(!SalesSummary.PAID_STATUSES.contains(OrderStatus.CANCELLED));
    }

    private static Order order(Instant createdAt, String total) {
        Order o = new Order();
        o.setCreatedAt(createdAt);
        o.setTotal(new BigDecimal(total));
        o.setStatus(OrderStatus.PAID);
        return o;
    }
}
