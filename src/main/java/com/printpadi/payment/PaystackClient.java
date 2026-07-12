package com.printpadi.payment;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Thin Paystack API client — port of the HTTP half of {@code printing/paystack.py}.
 * Amounts are in kobo (NGN × 100). Uses {@link HttpClient} and Jakarta JSON-P.
 *
 * <p>Docs: https://paystack.com/docs/api/transaction/
 */
@ApplicationScoped
public class PaystackClient {

    static final String API_BASE = "https://api.paystack.co";
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build();

    /** Port of paystack.is_configured. */
    public boolean isConfigured() {
        String key = secretKey();
        return key != null && !key.isBlank();
    }

    /**
     * Port of paystack.initialize_transaction's HTTP call: create a transaction and
     * return the checkout URL to redirect the customer to.
     */
    public String initializeTransaction(String email, long amountKobo, String reference,
                                        String callbackUrl, String customerName, String phone) {
        JsonObject payload = Json.createObjectBuilder()
                .add("email", email)
                .add("amount", amountKobo)
                .add("reference", reference)
                .add("callback_url", callbackUrl)
                .add("metadata", Json.createObjectBuilder()
                        .add("customer_name", customerName == null ? "" : customerName)
                        .add("phone", phone == null ? "" : phone))
                .build();

        HttpRequest request = HttpRequest.newBuilder(URI.create(API_BASE + "/transaction/initialize"))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + secretKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();

        JsonObject body = send(request, "initialize");
        if (body == null) {
            throw new PaystackException("Paystack initialize returned no body");
        }
        JsonObject data = body.getJsonObject("data");
        if (data == null || !data.containsKey("authorization_url")) {
            throw new PaystackException("Paystack initialize response missing authorization_url");
        }
        return data.getString("authorization_url");
    }

    /**
     * Port of paystack.verify_transaction: returns the transaction {@code data}
     * object, or {@code null} when Paystack replies 404.
     */
    public JsonObject verifyTransaction(String reference) {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(API_BASE + "/transaction/verify/" + reference))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + secretKey())
                .GET()
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return null;
            }
            if (response.statusCode() >= 400) {
                throw new PaystackException("Paystack verify HTTP " + response.statusCode());
            }
            JsonObject body = parse(response.body());
            return body == null ? null : body.getJsonObject("data");
        } catch (PaystackException e) {
            throw e;
        } catch (Exception e) {
            throw new PaystackException("Paystack verify failed", e);
        }
    }

    private JsonObject send(HttpRequest request, String what) {
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new PaystackException("Paystack " + what + " HTTP " + response.statusCode());
            }
            return parse(response.body());
        } catch (PaystackException e) {
            throw e;
        } catch (Exception e) {
            throw new PaystackException("Paystack " + what + " failed", e);
        }
    }

    private static JsonObject parse(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try (JsonReader reader = Json.createReader(new StringReader(body))) {
            return reader.readObject();
        }
    }

    String secretKey() {
        return System.getenv("PAYSTACK_SECRET_KEY");
    }
}
