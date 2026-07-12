package com.printpadi.dashboard;

import com.printpadi.domain.Order;

/**
 * Sends the customer a status-update email.
 * <p>
 * TODO: When {@code com.printpadi.mail} lands, replace the no-op default with a
 * bridge that calls MailService (async status update). Do not create the mail
 * package from the dashboard agent.
 */
public interface CustomerNotifier {

    void notifyStatusChange(Order order);
}
