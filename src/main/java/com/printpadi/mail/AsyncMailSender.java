package com.printpadi.mail;

import jakarta.ejb.Asynchronous;
import jakarta.ejb.Stateless;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Fire-and-forget SMTP delivery so a customer request never waits on the mail
 * server — the EJB equivalent of Django's daemon-thread {@code _safe_send}.
 *
 * <p>Port of the transport half of {@code printing/emails.py}: Brevo SMTP with a
 * hard 10-second connect/read/write timeout (a Brevo stall used to hang the
 * payment callback ~2 minutes). When no SMTP password is configured the message
 * is logged instead of sent, mirroring Django's console email backend.
 */
@Stateless
public class AsyncMailSender {

    private static final Logger LOG = Logger.getLogger(AsyncMailSender.class.getName());
    /** settings.EMAIL_TIMEOUT default 10s, in milliseconds. */
    static final String TIMEOUT_MS = "10000";

    /**
     * Deliver an already-composed message. Runs in a container-managed thread and
     * touches no JPA entities (the body is fully rendered by the caller), so a
     * detached entity can never trip it. Swallows all errors — an email hiccup
     * must never break an order.
     */
    @Asynchronous
    public void deliver(String subject, String body, List<String> recipients) {
        List<String> to = recipients.stream().filter(r -> r != null && !r.isBlank()).toList();
        if (to.isEmpty()) {
            return;
        }
        String host = env("EMAIL_HOST", "smtp-relay.brevo.com");
        String user = env("EMAIL_HOST_USER", "");
        String password = env("EMAIL_HOST_PASSWORD", "");
        String from = env("DEFAULT_FROM_EMAIL", "orders@localhost");

        if (password.isBlank()) {
            // Console backend parity: no SMTP configured (local dev).
            LOG.info(() -> "[email:console] To " + to + " | " + subject + "\n" + body);
            return;
        }

        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", env("EMAIL_PORT", "587"));
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.connectiontimeout", TIMEOUT_MS);
            props.put("mail.smtp.timeout", TIMEOUT_MS);
            props.put("mail.smtp.writetimeout", TIMEOUT_MS);

            final String smtpUser = user;
            final String smtpPassword = password;
            Session session = Session.getInstance(props, new jakarta.mail.Authenticator() {
                @Override
                protected jakarta.mail.PasswordAuthentication getPasswordAuthentication() {
                    return new jakarta.mail.PasswordAuthentication(smtpUser, smtpPassword);
                }
            });

            MimeMessage message = new MimeMessage(session);
            message.setFrom(InternetAddress.parse(from)[0]);
            for (String recipient : to) {
                message.addRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
            }
            message.setSubject(subject, "UTF-8");
            message.setText(body, "UTF-8");
            Transport.send(message);
        } catch (Exception e) {
            LOG.log(Level.WARNING, e, () -> "Failed to send email '" + subject + "' to " + to);
        }
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
