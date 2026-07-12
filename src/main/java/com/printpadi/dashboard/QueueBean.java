package com.printpadi.dashboard;

import com.printpadi.domain.Order;
import com.printpadi.domain.OrderStatus;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Orders queue — port of {@code dashboard.views.queue} + inline status/delete
 * from {@code _order_card.html}.
 */
@Named("queueBean")
@ViewScoped
public class QueueBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Map<String, Set<OrderStatus>> FILTERS = new LinkedHashMap<>();

    static {
        FILTERS.put("active", SalesSummary.ACTIVE_STATUSES);
        FILTERS.put("pending", EnumSet.of(OrderStatus.PENDING_PAYMENT));
        FILTERS.put("completed", EnumSet.of(OrderStatus.COMPLETED));
        FILTERS.put("cancelled", EnumSet.of(OrderStatus.CANCELLED));
        FILTERS.put("all", EnumSet.allOf(OrderStatus.class));
    }

    @Inject
    private OrderRepository orderRepository;

    @Inject
    private CustomerNotifier customerNotifier;

    private String tab = "active";
    private List<Order> orders = new ArrayList<>();
    private SalesSummary.Totals today = new SalesSummary.Totals(0, null);
    private SalesSummary.Totals week = new SalesSummary.Totals(0, null);

    /** Per-card status selection (reference → status value). */
    private Map<String, String> statusByRef = new LinkedHashMap<>();
    private Map<String, Boolean> notifyByRef = new LinkedHashMap<>();

    @PostConstruct
    void init() {
        load();
    }

    public void load() {
        if (!FILTERS.containsKey(tab)) {
            tab = "active";
        }
        orders = orderRepository.findByStatuses(FILTERS.get(tab), 100);
        statusByRef.clear();
        notifyByRef.clear();
        for (Order o : orders) {
            statusByRef.put(o.getReference(), o.getStatus().getValue());
            notifyByRef.put(o.getReference(), Boolean.TRUE);
        }

        ZoneId zone = SalesSummary.zone();
        Instant now = Instant.now();
        Instant todayStart = SalesSummary.todayStart(now, zone);
        Instant weekStart = SalesSummary.weekStart(now, zone);
        List<Order> paidWeek = orderRepository.findPaidSince(weekStart);
        today = SalesSummary.totals(paidWeek, todayStart);
        week = SalesSummary.totals(paidWeek, weekStart);
    }

    public void onTab() {
        load();
    }

    public String updateStatus(String reference) {
        Order order = orderRepository.findByReference(reference);
        if (order == null) {
            return null;
        }
        String newValue = statusByRef.getOrDefault(reference, order.getStatus().getValue());
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.fromValue(newValue);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (newStatus != order.getStatus()) {
            order.changeStatus(newStatus, Instant.now());
            orderRepository.merge(order);
            if (Boolean.TRUE.equals(notifyByRef.get(reference))) {
                customerNotifier.notifyStatusChange(order);
            }
        }
        load();
        return null;
    }

    public String deleteOrder(String reference) {
        Order order = orderRepository.findByReference(reference);
        if (order != null) {
            orderRepository.deleteFully(order);
        }
        load();
        return null;
    }

    public List<String> getTabs() {
        return new ArrayList<>(FILTERS.keySet());
    }

    /** Django {@code |capfirst} for tab labels. */
    public String tabLabel(String tab) {
        if (tab == null || tab.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(tab.charAt(0)) + tab.substring(1);
    }

    public List<OrderStatus> getAllStatuses() {
        return Arrays.asList(OrderStatus.values());
    }

    public String statusBadgeClass(Order order) {
        if (order == null || order.getStatus() == null) {
            return "bg-brand-50 text-brand-800";
        }
        return switch (order.getStatus()) {
            case PENDING_PAYMENT -> "bg-amber-100 text-amber-800";
            case CANCELLED -> "bg-red-100 text-red-800";
            case COMPLETED -> "bg-slate-200 text-slate-600";
            default -> "bg-brand-50 text-brand-800";
        };
    }

    public String formatMoney(java.math.BigDecimal amount) {
        return MoneyFormat.naira(amount);
    }

    public String whatsappUrl(Order order) {
        String name = order.getCustomerName() == null ? "" : order.getCustomerName();
        String text = "Hello " + name + ", about your PrintPadi order " + order.getReference();
        try {
            text = java.net.URLEncoder.encode(text, java.nio.charset.StandardCharsets.UTF_8)
                    .replace("+", "%20");
        } catch (Exception ignored) {
            // charset always present
        }
        return "https://wa.me/" + order.getWhatsappNumber() + "?text=" + text;
    }

    public String ageLabel(Order order) {
        if (order.getCreatedAt() == null) {
            return "";
        }
        long seconds = Instant.now().getEpochSecond() - order.getCreatedAt().getEpochSecond();
        if (seconds < 60) {
            return seconds + " seconds ago";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + " minute" + (minutes == 1 ? "" : "s") + " ago";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " hour" + (hours == 1 ? "" : "s") + " ago";
        }
        long days = hours / 24;
        return days + " day" + (days == 1 ? "" : "s") + " ago";
    }

    public boolean hasBreakdown(Order order) {
        if (order == null) {
            return false;
        }
        boolean disc = order.getDiscountAmount() != null
                && order.getDiscountAmount().signum() != 0;
        boolean fee = order.getServiceFee() != null && order.getServiceFee().signum() != 0;
        return disc || fee;
    }

    // --- accessors ---

    public String getTab() {
        return tab;
    }

    public void setTab(String tab) {
        this.tab = tab;
    }

    public List<Order> getOrders() {
        return orders;
    }

    public SalesSummary.Totals getToday() {
        return today;
    }

    public SalesSummary.Totals getWeek() {
        return week;
    }

    public Map<String, String> getStatusByRef() {
        return statusByRef;
    }

    public Map<String, Boolean> getNotifyByRef() {
        return notifyByRef;
    }
}
