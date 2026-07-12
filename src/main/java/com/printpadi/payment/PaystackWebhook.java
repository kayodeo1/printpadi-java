package com.printpadi.payment;

import com.printpadi.domain.Order;

import jakarta.ejb.EJB;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Paystack webhook endpoint — port of {@code printing.views.webhook}. A plain
 * servlet (not JSF) so it can read the raw request body byte-for-byte to verify the
 * HMAC-SHA512 signature. Returns 401 when unconfigured or the signature is invalid,
 * 400 on malformed JSON, 200 otherwise.
 */
@WebServlet("/webhooks/paystack")
public class PaystackWebhook extends HttpServlet {

    @EJB
    private PaymentService paymentService;

    @jakarta.inject.Inject
    private PaystackClient client;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        byte[] body = readAll(req.getInputStream());
        String secret = System.getenv("PAYSTACK_SECRET_KEY");
        String signature = req.getHeader("x-paystack-signature");

        if (!client.isConfigured() || !PaystackSignature.valid(secret, body, signature)) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        JsonObject event;
        try (JsonReader reader = Json.createReader(new ByteArrayInputStream(body))) {
            event = reader.readObject();
        } catch (RuntimeException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        if ("charge.success".equals(event.getString("event", ""))) {
            JsonObject data = event.getJsonObject("data");
            if (data != null) {
                String reference = data.getString("reference", "");
                Order order = paymentService.resolveOrder(reference);
                if (order != null) {
                    Long kobo = data.containsKey("amount") && !data.isNull("amount")
                            ? data.getJsonNumber("amount").longValue() : null;
                    paymentService.markPaid(order.getId(), kobo, reference, data.toString());
                }
            }
        }
        resp.setStatus(HttpServletResponse.SC_OK);
    }

    private static byte[] readAll(InputStream in) throws IOException {
        return in.readAllBytes();
    }
}
