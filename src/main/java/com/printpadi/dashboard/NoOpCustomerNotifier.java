package com.printpadi.dashboard;

import com.printpadi.domain.Order;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Default notifier until {@code com.printpadi.mail} is available.
 * TODO: swap for a mail-backed implementation.
 */
@ApplicationScoped
public class NoOpCustomerNotifier implements CustomerNotifier {

    @Override
    public void notifyStatusChange(Order order) {
        // no-op
    }
}
